package com.malevolentgods.fourtwenty.tiedye;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Tie-dye's blocks and items (specs/018-tie-dye-shack). Core, so a dyed thing loads and keeps its look with or without MineColonies
 * (FR-020). The Tie Dye Shack that makes them colony-side lives under compat/minecolonies/tiedye.
 */
public final class ModTieDye {
    private ModTieDye() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("fourtwenty");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("fourtwenty");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "fourtwenty");
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "fourtwenty");

    public static final DeferredHolder<Block, TieDyeBlocks.Hemp> HEMP = BLOCKS.register("tie_dyed_hemp", () -> new TieDyeBlocks.Hemp(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8f).sound(SoundType.WOOL)));
    public static final DeferredHolder<Item, TieDyeItem> HEMP_ITEM = ITEMS.register("tie_dyed_hemp", () -> new TieDyeItem(HEMP.get(), new Item.Properties()));

    public static final DeferredHolder<Block, TieDyeFurniture.Rug> RUG = BLOCKS.register("tie_dyed_rug", () -> new TieDyeFurniture.Rug(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.1f).sound(SoundType.WOOL).ignitedByLava().noOcclusion()));
    public static final DeferredHolder<Item, TieDyeItem> RUG_ITEM = ITEMS.register("tie_dyed_rug", () -> new TieDyeItem(RUG.get(), new Item.Properties()));

    public static final DeferredHolder<Block, TieDyeFurniture.Couch> COUCH = BLOCKS.register("tie_dyed_couch", () -> new TieDyeFurniture.Couch(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8f).sound(SoundType.WOOL).ignitedByLava().noOcclusion()));
    public static final DeferredHolder<Item, TieDyeItem> COUCH_ITEM = ITEMS.register("tie_dyed_couch", () -> new TieDyeItem(COUCH.get(), new Item.Properties()));

    /** Tie-dyed Fancy Beds, one per wood (the frame is the wood's), by wood. */
    public static final java.util.Map<String, DeferredHolder<Block, TieDyeFurniture.Bed>> BEDS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, DeferredHolder<Item, TieDyeBedItem>> BED_ITEMS = new java.util.LinkedHashMap<>();

    static {
        for (String wood : com.malevolentgods.fourtwenty.registry.ModBlocks.SIDE_TABLE_WOODS) {
            var bed = BLOCKS.register("tie_dyed_" + wood + "_bed", () -> new TieDyeFurniture.Bed(BlockBehaviour.Properties.of().strength(0.2f)
                    .sound(SoundType.WOOD).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).ignitedByLava()));
            BEDS.put(wood, bed);
            BED_ITEMS.put(wood, ITEMS.register("tie_dyed_" + wood + "_bed", () -> new TieDyeBedItem(bed.get(), new Item.Properties().stacksTo(1))));
        }
    }

    public static final DeferredHolder<Item, TieDyeShirtItem> SHIRT = ITEMS.register("tie_dye_shirt", () -> new TieDyeShirtItem(new Item.Properties()));

    public static final DeferredHolder<Block, DyeVatBlock> DYE_VAT = BLOCKS.register("dye_vat", () -> new DyeVatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredHolder<Item, net.minecraft.world.item.BlockItem> DYE_VAT_ITEM = ITEMS.register("dye_vat",
            () -> new net.minecraft.world.item.BlockItem(DYE_VAT.get(), new Item.Properties()));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<DyeVatMenu>> DYE_VAT_MENU =
            MENUS.register("dye_vat", () -> new net.minecraft.world.inventory.MenuType<>(DyeVatMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<Item, HippieHelperItem> HIPPIE_HELPER = ITEMS.register("hippie_helper", () -> new HippieHelperItem(new Item.Properties()));

    /** Every tie-dyed block, for the block entity type and the colour handlers. */
    public static List<Block> blocks() {
        List<Block> out = new ArrayList<>();
        out.add(HEMP.get());
        out.add(RUG.get());
        out.add(COUCH.get());
        for (var bed : BEDS.values()) out.add(bed.get());
        return out;
    }

    /** Every tie-dyed item, for the colour handlers and item properties. */
    public static List<Item> items() {
        List<Item> out = new ArrayList<>();
        out.add(HEMP_ITEM.get());
        out.add(RUG_ITEM.get());
        out.add(COUCH_ITEM.get());
        for (var bed : BED_ITEMS.values()) out.add(bed.get());
        out.add(SHIRT.get());
        return out;
    }

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TieDyeBlockEntity>> ENTITY = ENTITIES.register("tie_dye",
            () -> BlockEntityType.Builder.of(TieDyeBlockEntity::new, blocks().toArray(Block[]::new)).build(null));

    /** A stack of a tie-dyed item in a look. */
    public static ItemStack stack(Item item, TieDye look, int count) {
        ItemStack s = new ItemStack(item, count);
        s.set(com.malevolentgods.fourtwenty.registry.ModDataComponents.TIE_DYE.get(), look);
        return s;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() != com.malevolentgods.fourtwenty.registry.ModCreativeTabs.FOUR_TWENTY_TAB.getKey()) return;
            event.accept(HIPPIE_HELPER.get());
            event.accept(DYE_VAT_ITEM.get());
            List<Item> kinds = new ArrayList<>(List.of(HEMP_ITEM.get(), RUG_ITEM.get(), COUCH_ITEM.get(), BED_ITEMS.get("oak").get(), SHIRT.get()));
            for (Item kind : kinds) {
                for (int p = 0; p < com.malevolentgods.fourtwenty.domain.tiedye.TieDyeRules.PATTERNS.size(); p++) {
                    event.accept(stack(kind, new TieDye(p, Colourways.list().get(p % Colourways.list().size()).id()), 1));
                }
            }
        });
    }
}
