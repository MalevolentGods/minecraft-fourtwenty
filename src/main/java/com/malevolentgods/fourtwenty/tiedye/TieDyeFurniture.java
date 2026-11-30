package com.malevolentgods.fourtwenty.tiedye;

import com.malevolentgods.fourtwenty.block.CouchBlock;
import com.malevolentgods.fourtwenty.block.FancyBedBlock;
import com.malevolentgods.fourtwenty.block.RugBlock;
import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import java.util.Objects;

/**
 * Tie-dyed rugs, couches and beds (specs/018-tie-dye-shack research R2): the plain natural pieces with their fabric in a pattern and
 * colourway. They draw the plain models with the fabric re-skinned (client/TieDyeReskin), so they keep every shape the plain ones have.
 */
public final class TieDyeFurniture {
    private TieDyeFurniture() {}

    /** Whether two looks are the same pattern and colourway (a rug joins only those). */
    static boolean same(TieDye a, TieDye b) {
        return a != null && b != null && a.pattern() == b.pattern() && Objects.equals(a.colourway(), b.colourway());
    }

    /** A tie-dyed rug: joins only rugs of its own pattern and colourway, and spreads its pattern over squares on the floor. */
    public static final class Rug extends RugBlock implements EntityBlock {
        public static final MapCodec<Rug> CODEC = simpleCodec(Rug::new);
        /** The look of a rug being placed, before its block entity has it. */
        private static final ThreadLocal<TieDye> PLACING = new ThreadLocal<>();

        public Rug(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(TieDyeBlocks.PATTERN, 0));
        }

        @Override public @Nonnull MapCodec<? extends CarpetBlock> codec() { return CODEC; }

        @Override protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TieDyeBlocks.PATTERN);
        }

        private TieDye own(LevelReader level, BlockPos pos) {
            TieDye placing = PLACING.get();
            if (placing != null) return placing;
            return TieDyeBlocks.look(level, pos);
        }

        @Override public BlockState connected(LevelReader level, BlockPos pos, BlockState state) {
            TieDye look = own(level, pos);
            for (int i = 0; i < OFFSETS.length; i++) {
                BlockPos p = pos.offset(OFFSETS[i][0], 0, OFFSETS[i][1]);
                state = state.setValue(PROPERTIES[i], level.getBlockState(p).is(this) && same(look, TieDyeBlocks.look(level, p)));
            }
            return state;
        }

        @Override public BlockState getStateForPlacement(@Nonnull BlockPlaceContext context) {
            ItemStack stack = context.getItemInHand();
            PLACING.set(stack.get(ModDataComponents.TIE_DYE.get()));
            try {
                return connected(context.getLevel(), context.getClickedPos(), defaultBlockState().setValue(TieDyeBlocks.PATTERN, TieDyeBlocks.pattern(stack)));
            } finally {
                PLACING.remove();
            }
        }

        @Override public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) { return new TieDyeBlockEntity(pos, state); }

        /** Once its look is in its block entity, it and the rugs round it work out their joins again. */
        @Override public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state, LivingEntity placer, @Nonnull ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level.isClientSide) return;
            rejoin(level, pos);
            for (int[] d : OFFSETS) rejoin(level, pos.offset(d[0], 0, d[1]));
            TieDyeBlocks.placed(level, pos, placer, stack);
        }

        private void rejoin(Level level, BlockPos p) {
            BlockState there = level.getBlockState(p);
            if (!there.is(this)) return;
            BlockState updated = connected(level, p, there);
            if (updated != there) level.setBlock(p, updated, Block.UPDATE_CLIENTS);
        }

        @Override protected void onRemove(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState next, boolean moved) {
            super.onRemove(state, level, pos, next, moved);
            if (!state.is(next.getBlock())) TieDyeFits.refresh(level, pos);
        }
    }

    /** A tie-dyed couch: a couch in every way, its cushions in a pattern. */
    public static final class Couch extends CouchBlock implements EntityBlock {
        public static final MapCodec<Couch> CODEC = simpleCodec(Couch::new);

        public Couch(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(TieDyeBlocks.PATTERN, 0));
        }

        @Override protected @Nonnull MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

        @Override protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TieDyeBlocks.PATTERN);
        }

        @Override public BlockState getStateForPlacement(@Nonnull BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            return state == null ? null : state.setValue(TieDyeBlocks.PATTERN, TieDyeBlocks.pattern(context.getItemInHand()));
        }

        @Override public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) { return new TieDyeBlockEntity(pos, state); }
    }

    /**
     * A tie-dyed Fancy Bed: a real bed (sleeping, respawn, joining into doubles and kings), its blanket in a pattern. Both halves keep the
     * look (the head drops the bed); dye doesn't recolour it.
     */
    public static final class Bed extends FancyBedBlock {
        public Bed(Properties properties) { super(properties); }

        @Override public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) { return new TieDyeBlockEntity(pos, state); }

        @Override public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state, LivingEntity placer, @Nonnull ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (level.isClientSide) return;
            TieDye look = stack.get(ModDataComponents.TIE_DYE.get());
            if (look == null) return;
            BlockPos other = pos.relative(state.getValue(FACING).getOpposite().getOpposite());
            if (state.getValue(PART) == BedPart.HEAD) other = pos.relative(state.getValue(FACING).getOpposite());
            for (BlockPos p : java.util.List.of(pos, other)) {
                if (level.getBlockEntity(p) instanceof TieDyeBlockEntity be) be.setLook(look);
            }
        }

        @Override protected @Nonnull ItemInteractionResult useItemOn(@Nonnull ItemStack stack, @Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                                                                     @Nonnull Player player, @Nonnull InteractionHand hand, @Nonnull BlockHitResult hit) {
            if (stack.getItem() instanceof DyeItem) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
    }
}
