package com.malevolentgods.fourtwenty.tiedye;

import com.malevolentgods.fourtwenty.domain.tiedye.HippieRules;
import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The Hippie Helper (specs/018-tie-dye-shack): with tie-dyed blocks in the other hand, a click lays a whole N x N square of them against
 * the face clicked, so a big pattern goes down in one go. Sneak and scroll (or sneak and use it in the air) to pick N, 1 to 5; it never
 * lays a square bigger than the blocks are dyed to spread across. On a wall the square runs right and up from the block clicked; on a
 * floor or ceiling, right and away.
 */
public class HippieHelperItem extends Item {
    public HippieHelperItem(Properties properties) { super(properties.stacksTo(1)); }

    public static int size(ItemStack helper) {
        Integer s = helper.get(ModDataComponents.HIPPIE_SIZE.get());
        return s == null ? HippieRules.START : HippieRules.clamp(s);
    }

    public static void setSize(ItemStack helper, int size) { helper.set(ModDataComponents.HIPPIE_SIZE.get(), HippieRules.clamp(size)); }

    /** Why a square can't go down. */
    public enum Problem {
        NO_BLOCKS("tiedye.fourtwenty.hippie.need_blocks"), TOO_FEW("tiedye.fourtwenty.hippie.too_few"), BLOCKED("tiedye.fourtwenty.hippie.blocked");

        public final String key;

        Problem(String key) { this.key = key; }
    }

    /** Where a square would go: its side, its cells, which are free, and what (if anything) stops it. Worked out alike on client and server. */
    public record Plan(int n, Direction face, List<BlockPos> cells, List<Boolean> free, @Nullable Problem problem) {}

    /** The hand holding the tie-dyed blocks, given the hand holding the Helper. */
    public static InteractionHand otherHand(InteractionHand helperHand) {
        return helperHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    public static Plan plan(Level level, Player player, InteractionHand helperHand, BlockHitResult hit) {
        ItemStack helper = player.getItemInHand(helperHand);
        ItemStack blocks = player.getItemInHand(otherHand(helperHand));
        TieDye look = blocks.getItem() instanceof TieDyeItem ? blocks.get(ModDataComponents.TIE_DYE.get()) : null;
        int n = HippieRules.laid(size(helper), look == null ? 1 : look.square());
        Direction face = hit.getDirection();
        BlockPos start = level.getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(face);
        Direction u, v;
        if (face.getAxis() == Direction.Axis.Y) {
            v = player.getDirection();
            u = v.getClockWise();
        } else {
            u = face.getCounterClockWise();
            v = Direction.UP;
        }
        BlockState state = look == null ? null : ((BlockItem) blocks.getItem()).getBlock().defaultBlockState();
        List<BlockPos> cells = new ArrayList<>();
        List<Boolean> free = new ArrayList<>();
        boolean allFree = true;
        for (int[] c : HippieRules.cells(n)) {
            BlockPos p = start.relative(u, c[0]).relative(v, c[1]);
            boolean ok = level.isInWorldBounds(p) && level.getBlockState(p).canBeReplaced() && player.mayUseItemAt(p, face, blocks)
                    && (state == null || level.isUnobstructed(state, p, CollisionContext.of(player)));
            cells.add(p);
            free.add(ok);
            allFree &= ok;
        }
        Problem problem = look == null ? Problem.NO_BLOCKS
                : !player.getAbilities().instabuild && blocks.getCount() < HippieRules.needed(n) ? Problem.TOO_FEW
                : !allFree ? Problem.BLOCKED : null;
        return new Plan(n, face, cells, free, problem);
    }

    @Override public @Nonnull InteractionResult useOn(@Nonnull UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = context.getLevel();
        InteractionHand hand = context.getHand();
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
        Plan plan = plan(level, player, hand, hit);
        if (plan.problem() != null) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable(plan.problem().key, plan.n(), HippieRules.needed(plan.n())), true);
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        InteractionHand blocksHand = otherHand(hand);
        ItemStack blocks = player.getItemInHand(blocksHand);
        BlockItem item = (BlockItem) blocks.getItem();
        for (BlockPos p : plan.cells()) {
            if (blocks.isEmpty()) break;
            item.place(new BlockPlaceContext(level, player, blocksHand, blocks, new BlockHitResult(Vec3.atCenterOf(p), plan.face(), p, false)));
        }
        return InteractionResult.CONSUME;
    }

    /** Sneak and use it in the air: the next size up, wrapping back to 1. */
    @Override public @Nonnull InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player, @Nonnull InteractionHand hand) {
        ItemStack helper = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(helper);
        if (!level.isClientSide()) {
            setSize(helper, HippieRules.scroll(size(helper), 1));
            player.displayClientMessage(sizeLine(helper), true);
        }
        return InteractionResultHolder.sidedSuccess(helper, level.isClientSide());
    }

    public static Component sizeLine(ItemStack helper) { return Component.translatable("tiedye.fourtwenty.hippie.size", size(helper)); }

    @Override public void appendHoverText(@Nonnull ItemStack stack, @Nonnull TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        tooltip.add(sizeLine(stack).copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tiedye.fourtwenty.hippie.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
