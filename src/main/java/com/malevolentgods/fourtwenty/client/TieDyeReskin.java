package com.malevolentgods.fourtwenty.client;

import com.malevolentgods.fourtwenty.domain.tiedye.TieDyeRules;
import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import com.malevolentgods.fourtwenty.tiedye.TieDye;
import com.malevolentgods.fourtwenty.tiedye.TieDyeBlockEntity;
import com.malevolentgods.fourtwenty.tiedye.TieDyeBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Tie-dyed rugs, couches and beds (specs/018-tie-dye-shack research R2): the plain piece's own model, with every quad of its fabric
 * (the sprites {@code fabric} accepts) swapped for the pattern's four slot layers, tinted 0-3. A layer's UVs come from where the quad sits
 * in the block, so the pattern runs on across faces and blocks; a rug's top also spreads over its square on the floor (research R11).
 * The pattern comes from the block state, from the block entity's model data (beds) or, for an item, from its component.
 */
final class TieDyeReskin extends BakedModelWrapper<BakedModel> {
    private static final int STRIDE = 8, POS = 0, UV = 4;

    private final Predicate<String> fabric;
    /** The pattern an item model draws, or -1 for a block model. */
    private final int itemPattern;
    private final Map<Key, List<BakedQuad>> cache = new ConcurrentHashMap<>();
    private final Map<Integer, TieDyeReskin> forItems = new ConcurrentHashMap<>();

    TieDyeReskin(BakedModel original, Predicate<String> fabric) { this(original, fabric, -1); }

    private TieDyeReskin(BakedModel original, Predicate<String> fabric, int itemPattern) {
        super(original);
        this.fabric = fabric;
        this.itemPattern = itemPattern;
    }

    @Override public @Nonnull List<BakedQuad> getQuads(BlockState state, Direction side, @Nonnull RandomSource rand, @Nonnull ModelData data, RenderType type) {
        int pattern = itemPattern;
        int[] fits = null;
        if (pattern < 0) {
            if (state != null && state.hasProperty(TieDyeBlocks.PATTERN)) pattern = state.getValue(TieDyeBlocks.PATTERN);
            else {
                Integer p = data.get(TieDyeBlockEntity.PATTERN);
                pattern = p == null ? 0 : p;
            }
            fits = data.get(TieDyeBlockEntity.FITS);
        }
        List<BakedQuad> in = super.getQuads(state, side, rand, data, type);
        List<BakedQuad> out = new ArrayList<>(in.size() * 2);
        for (BakedQuad quad : in) {
            if (!fabric.test(quad.getSprite().contents().name().getPath())) {
                out.add(quad);
                continue;
            }
            int plane = plane(quad.getDirection());
            int n = 1, i = 0, j = 0;
            if (fits != null && fits.length >= 9) {
                n = Math.max(1, Math.min(5, fits[plane * 3]));
                i = fits[plane * 3 + 1];
                j = fits[plane * 3 + 2];
            }
            Key key = new Key(quad, (((pattern * 8 + n) * 8 + i) * 8) + j);
            final int fp = pattern, fn = n, fi = i, fj = j;
            out.addAll(cache.computeIfAbsent(key, k -> reskin(quad, fp, fn, fi, fj)));
        }
        return out;
    }

    /** A fabric quad (by identity) and the pattern and fit it's drawn in. */
    private record Key(BakedQuad quad, int look) {}

    private static int plane(Direction d) {
        return switch (d.getAxis()) {
            case X -> 0;
            case Z -> 1;
            case Y -> 2;
        };
    }

    /** The quad redrawn as the pattern's four slot layers. */
    private static List<BakedQuad> reskin(BakedQuad quad, int pattern, int n, int i, int j) {
        var atlas = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);
        int[] src = quad.getVertices();
        List<BakedQuad> out = new ArrayList<>(TieDyeRules.SLOTS);
        for (int slot = 0; slot < TieDyeRules.SLOTS; slot++) {
            TextureAtlasSprite sprite = atlas.getSprite(ResourceLocation.fromNamespaceAndPath("fourtwenty",
                    "block/tie_dye/" + TieDyeRules.PATTERNS.get(pattern) + "_" + slot));
            int[] v = src.clone();
            for (int k = 0; k < 4; k++) {
                int at = k * STRIDE;
                float x = Float.intBitsToFloat(v[at + POS]), y = Float.intBitsToFloat(v[at + POS + 1]), z = Float.intBitsToFloat(v[at + POS + 2]);
                float u, w;
                switch (quad.getDirection().getAxis()) {
                    case X -> { u = (i + frac(z)) / n; w = (n - 1 - j + (1 - frac(y))) / n; }
                    case Z -> { u = (i + frac(x)) / n; w = (n - 1 - j + (1 - frac(y))) / n; }
                    default -> { u = (i + frac(x)) / n; w = (j + frac(z)) / n; }
                }
                v[at + UV] = Float.floatToRawIntBits(sprite.getU(clamp(u)));
                v[at + UV + 1] = Float.floatToRawIntBits(sprite.getV(clamp(w)));
            }
            out.add(new BakedQuad(v, slot, quad.getDirection(), sprite, quad.isShade(), quad.hasAmbientOcclusion()));
        }
        return out;
    }

    /** A coordinate within its block, 0-1 (model positions can run a little past the block). */
    private static float frac(float c) { return c < 0 ? 0 : c > 1 ? 1 : c; }

    private static float clamp(float c) { return Math.max(0, Math.min(1, c)); }

    @Override public @Nonnull ChunkRenderTypeSet getRenderTypes(@Nonnull BlockState state, @Nonnull RandomSource rand, @Nonnull ModelData data) {
        return ChunkRenderTypeSet.of(RenderType.cutoutMipped());
    }

    @Override public @Nonnull List<RenderType> getRenderTypes(@Nonnull ItemStack stack, boolean fabulous) {
        return List.of(net.neoforged.neoforge.client.RenderTypeHelper.getEntityRenderType(RenderType.cutout(), fabulous));
    }

    @Override public @Nonnull ItemOverrides getOverrides() {
        if (itemPattern >= 0) return ItemOverrides.EMPTY;
        return new ItemOverrides() {
            @Override public BakedModel resolve(@Nonnull BakedModel model, @Nonnull ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                BakedModel base = originalModel.getOverrides().resolve(originalModel, stack, level, entity, seed);
                TieDye look = stack.get(ModDataComponents.TIE_DYE.get());
                int pattern = look == null ? 0 : look.pattern();
                if (base != originalModel && base != null) return new TieDyeReskin(base, fabric, pattern);
                return forItems.computeIfAbsent(pattern, p -> new TieDyeReskin(originalModel, fabric, p));
            }
        };
    }
}
