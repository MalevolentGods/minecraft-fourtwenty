package com.malevolentgods.fourtwenty.tiedye;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

/**
 * A placed tie-dyed block's colourway (research R1): its pattern is in the block state, its colourway here. Taken from the item on
 * placement and given back to the drop (as the item's `fourtwenty:tie_dye` component); sent to clients, which re-mesh the block so its
 * colour handler tints the pattern's four slots.
 */
public class TieDyeBlockEntity extends BlockEntity {
    private String colourway = "ashtray";
    /** The pattern, for blocks with no pattern in their state (beds: a pattern property there would be too many states). */
    private int pattern = 0;
    /** The biggest square it spreads across (from the Shack level it was dyed at). */
    private int square = com.malevolentgods.fourtwenty.domain.tiedye.SquareFit.MAX;
    /** Its square in each plane (research R11): n, i, j for planes 0, 1, 2 (see {@link TieDyeFits}). */
    private int[] fits = {1, 0, 0, 1, 0, 0, 1, 0, 0};
    /** The square size it's pinned to by a Hippie Helper (it then tiles with the pinned blocks it touches), or 0 to fit itself to its neighbours. */
    private int pinned = 0;
    /** The fits for the custom model, client side. */
    public static final net.neoforged.neoforge.client.model.data.ModelProperty<int[]> FITS = new net.neoforged.neoforge.client.model.data.ModelProperty<>();
    /** The pattern and colourway for the re-skinned models (rugs, couches, beds), client side. */
    public static final net.neoforged.neoforge.client.model.data.ModelProperty<Integer> PATTERN = new net.neoforged.neoforge.client.model.data.ModelProperty<>();

    public TieDyeBlockEntity(BlockPos pos, BlockState state) { super(ModTieDye.ENTITY.get(), pos, state); }

    public String colourway() { return colourway; }

    public int square() { return square; }

    public void setColourway(String id) {
        if (id == null || id.equals(colourway)) return;
        colourway = id;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        TieDyeFits.refresh(level, worldPosition);
    }

    public int[] fits() { return fits.clone(); }

    public int pinned() { return pinned; }

    /** Pins it to a square size; {@link TieDyeFits} then works out its cells from the pinned blocks it's joined to. */
    public void pin(int size) {
        pinned = size;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Set by {@link TieDyeFits}; sent to clients when it changes. */
    public void setFits(int[] next) {
        if (java.util.Arrays.equals(fits, next)) return;
        fits = next.clone();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override public @Nonnull net.neoforged.neoforge.client.model.data.ModelData getModelData() {
        return net.neoforged.neoforge.client.model.data.ModelData.builder().with(FITS, fits.clone()).with(PATTERN, look().pattern()).build();
    }

    public TieDye look() {
        BlockState state = getBlockState();
        return new TieDye(state.hasProperty(TieDyeBlocks.PATTERN) ? state.getValue(TieDyeBlocks.PATTERN) : pattern, colourway, square);
    }

    /** Takes on a whole look (a bed's head copying its foot). */
    public void setLook(TieDye look) {
        pattern = look.pattern();
        square = look.square();
        colourway = look.colourway();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override protected void applyImplicitComponents(@Nonnull DataComponentInput input) {
        TieDye look = input.get(com.malevolentgods.fourtwenty.registry.ModDataComponents.TIE_DYE.get());
        if (look != null) {
            colourway = look.colourway();
            square = look.square();
            pattern = look.pattern();
        }
    }

    @Override protected void collectImplicitComponents(@Nonnull DataComponentMap.Builder builder) {
        builder.set(com.malevolentgods.fourtwenty.registry.ModDataComponents.TIE_DYE.get(), look());
    }

    @Override public void removeComponentsFromTag(@Nonnull CompoundTag tag) {
        tag.remove("colourway");
        tag.remove("square");
        tag.remove("pattern");
    }

    @Override protected void saveAdditional(@Nonnull CompoundTag tag, @Nonnull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("colourway", colourway);
        tag.putInt("square", square);
        tag.putInt("pattern", pattern);
        tag.putIntArray("fits", fits);
        if (pinned > 0) tag.putInt("pinned", pinned);
    }

    @Override protected void loadAdditional(@Nonnull CompoundTag tag, @Nonnull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        String before = colourway;
        int beforePattern = pattern;
        int[] beforeFits = fits;
        if (tag.contains("colourway")) colourway = tag.getString("colourway");
        if (tag.contains("square")) square = tag.getInt("square");
        if (tag.contains("pattern")) pattern = tag.getInt("pattern");
        pinned = tag.getInt("pinned");
        if (tag.contains("fits")) {
            int[] f = tag.getIntArray("fits");
            if (f.length == fits.length) fits = f;
        }
        // on a client the colour and the squares come from here, so re-mesh when they arrive or change
        if (level != null && level.isClientSide() && (!before.equals(colourway) || beforePattern != pattern || !java.util.Arrays.equals(beforeFits, fits))) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override public @Nonnull CompoundTag getUpdateTag(@Nonnull HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putString("colourway", colourway);
        tag.putInt("pattern", pattern);
        tag.putIntArray("fits", fits);
        if (pinned > 0) tag.putInt("pinned", pinned);
        return tag;
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void onLoad() {
        super.onLoad();
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
    }
}
