package com.malevolentgods.fourtwenty;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import com.malevolentgods.fourtwenty.registry.ModBlocks;
import com.malevolentgods.fourtwenty.registry.ModItems;
import com.malevolentgods.fourtwenty.registry.ModCreativeTabs;
import com.malevolentgods.fourtwenty.registry.ModFeatures;
import com.malevolentgods.fourtwenty.registry.ModBlockEntities;
import com.malevolentgods.fourtwenty.registry.ModMenuTypes;
import com.malevolentgods.fourtwenty.util.DelayedEffectManager;

@Mod("fourtwenty")
public class FourTwenty {
    public FourTwenty(IEventBus bus, net.neoforged.fml.ModContainer container) {
        if (net.neoforged.fml.ModList.get().isLoaded("minecolonies")) {
            com.malevolentgods.fourtwenty.compat.minecolonies.ColonyIntegration.register(bus, container);
        }
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) ->
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.WEED_BONG.get(), (entity, side) -> entity.itemHandler()));

        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, com.malevolentgods.fourtwenty.processing.ProcessingConfig.SPEC, "fourtwenty-processing-server.toml");
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, com.malevolentgods.fourtwenty.gear.GearConfig.SPEC, "fourtwenty-gear-server.toml");
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, com.malevolentgods.fourtwenty.lights.LightsConfig.SPEC, "fourtwenty-lights-server.toml");
        com.malevolentgods.fourtwenty.util.HotboxNetwork.register(bus);
        bus.addListener((net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent event) ->
            event.register(com.malevolentgods.fourtwenty.blockentity.HotboxBlockEntity.TICKETS));

        // Initialize delayed effect system
        DelayedEffectManager.init();
        
        // Register items and blocks first
        com.malevolentgods.fourtwenty.registry.ModTerpenes.init();
        com.malevolentgods.fourtwenty.registry.ModPower.init();
        com.malevolentgods.fourtwenty.registry.ModPower.register(bus);
        com.malevolentgods.fourtwenty.terpene.TerpeneNetwork.register(bus);
        com.malevolentgods.fourtwenty.handbook.HandbookNetwork.register(bus);
        com.malevolentgods.fourtwenty.handbook.SashSlot.register(bus);
        ModBlocks.BLOCKS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.malevolentgods.fourtwenty.util.BongBuffs::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.malevolentgods.fourtwenty.processing.StarterSeeds::loggedIn);
        com.malevolentgods.fourtwenty.gear.ModGear.register(bus);
        com.malevolentgods.fourtwenty.lights.ModLights.init();
        com.malevolentgods.fourtwenty.electronics.ModElectronics.init();
        com.malevolentgods.fourtwenty.electronics.ModElectronics.register(bus);
        com.malevolentgods.fourtwenty.lights.ModLights.register(bus);
        ModItems.ITEMS.register(bus);
        com.malevolentgods.fourtwenty.registry.ModDataComponents.COMPONENTS.register(bus);
        com.malevolentgods.fourtwenty.registry.ModStrainData.LOOT_FUNCTIONS.register(bus);
        com.malevolentgods.fourtwenty.registry.FarmYieldModifier.register(bus);
        com.malevolentgods.fourtwenty.tiedye.ModTieDye.register(bus);
        com.malevolentgods.fourtwenty.paving.PenUpgradeRecipe.init();
        com.malevolentgods.fourtwenty.registry.ModStrainData.RECIPE_SERIALIZERS.register(bus);
        com.malevolentgods.fourtwenty.paving.PaveNetwork.register(bus);
        com.malevolentgods.fourtwenty.tiedye.HippieNetwork.register(bus);
        com.malevolentgods.fourtwenty.util.StrainEffects.register(bus);
        com.malevolentgods.fourtwenty.infuser.Infuser.register(bus);
        
        // Register block entities
        ModBlockEntities.BLOCK_ENTITIES.register(bus);
        com.malevolentgods.fourtwenty.registry.ModEntities.ENTITY_TYPES.register(bus);
        
        // Register menus
        ModMenuTypes.MENU_TYPES.register(bus);
        
        // Register world generation features
        ModFeatures.CONFIGURED_FEATURES.register(bus);
        ModFeatures.PLACED_FEATURES.register(bus);
        
        // Then register creative tabs
        ModCreativeTabs.CREATIVE_MODE_TABS.register(bus);
    }
}
