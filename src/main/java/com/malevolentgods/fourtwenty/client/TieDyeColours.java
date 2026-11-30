package com.malevolentgods.fourtwenty.client;

import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import com.malevolentgods.fourtwenty.tiedye.Colourways;
import com.malevolentgods.fourtwenty.tiedye.ModTieDye;
import com.malevolentgods.fourtwenty.tiedye.TieDye;
import com.malevolentgods.fourtwenty.tiedye.TieDyeBlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Tie-dye on screen (specs/018-tie-dye-shack research R1): each pattern is four greyscale slot masks with tint indices 0-3, and these
 * handlers colour slot k with the colourway's k-th colour, from the block entity for a placed block and from the item's component for an
 * item. Items pick their pattern's model by the `fourtwenty:pattern` property (pattern / 8).
 */
@EventBusSubscriber(modid = "fourtwenty", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TieDyeColours {
    private TieDyeColours() {}

    private static final int UNDYED = 0xFFFFFF;

    @SubscribeEvent
    public static void blocks(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            if (tint < 0 || level == null || pos == null) return UNDYED;
            return level.getBlockEntity(pos) instanceof TieDyeBlockEntity be ? Colourways.slotRgb(be.colourway(), tint) : UNDYED;
        }, ModTieDye.blocks().toArray(net.minecraft.world.level.block.Block[]::new));
    }

    @SubscribeEvent
    public static void items(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            TieDye look = stack.get(ModDataComponents.TIE_DYE.get());
            return tint < 0 || look == null ? 0xFFFFFFFF : 0xFF000000 | Colourways.slotRgb(look.colourway(), tint);
        }, ModTieDye.items().toArray(net.minecraft.world.level.ItemLike[]::new));
    }

    /** Tie-dyed hemp spreads its pattern over squares of blocks (research R11): its baked models are wrapped to draw by fit. */
    @SubscribeEvent
    public static void models(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event) {
        TieDyeModel.clearCache();
        for (var state : ModTieDye.HEMP.get().getStateDefinition().getPossibleStates()) {
            var location = net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(state);
            var model = event.getModels().get(location);
            if (model != null) event.getModels().put(location, new TieDyeModel(model));
        }
        // rugs, couches and beds: the plain piece's model with its fabric re-skinned
        java.util.function.Predicate<String> rug = path -> path.startsWith("block/rug/");
        java.util.function.Predicate<String> couch = path -> path.equals("block/hemp/natural");
        java.util.function.Predicate<String> bed = path -> path.startsWith("block/bed/blanket_") || path.startsWith("block/bed/runner_");
        reskin(event, ModTieDye.RUG.get(), ModTieDye.RUG_ITEM.get(), rug);
        reskin(event, ModTieDye.COUCH.get(), ModTieDye.COUCH_ITEM.get(), couch);
        for (var wood : ModTieDye.BEDS.keySet()) reskin(event, ModTieDye.BEDS.get(wood).get(), ModTieDye.BED_ITEMS.get(wood).get(), bed);
    }

    private static void reskin(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event, net.minecraft.world.level.block.Block block,
                               net.minecraft.world.item.Item item, java.util.function.Predicate<String> fabric) {
        for (var state : block.getStateDefinition().getPossibleStates()) {
            var location = net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(state);
            var model = event.getModels().get(location);
            if (model != null) event.getModels().put(location, new TieDyeReskin(model, fabric));
        }
        var inventory = net.minecraft.client.resources.model.ModelResourceLocation.inventory(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
        var model = event.getModels().get(inventory);
        if (model != null) event.getModels().put(inventory, new TieDyeReskin(model, fabric));
    }

    @SubscribeEvent
    public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(ModTieDye.DYE_VAT_MENU.get(), DyeVatScreen::new);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            var id = ResourceLocation.fromNamespaceAndPath("fourtwenty", "pattern");
            for (var item : ModTieDye.items()) {
                net.minecraft.client.renderer.item.ItemProperties.register(item, id, (stack, level, entity, seed) -> {
                    TieDye look = stack.get(ModDataComponents.TIE_DYE.get());
                    return look == null ? 0 : look.pattern() / 8f;
                });
            }
        });
    }
}
