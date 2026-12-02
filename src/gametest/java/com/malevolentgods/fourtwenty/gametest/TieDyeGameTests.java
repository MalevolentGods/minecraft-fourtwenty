package com.malevolentgods.fourtwenty.gametest;

import com.malevolentgods.fourtwenty.registry.ModDataComponents;
import com.malevolentgods.fourtwenty.tiedye.ModTieDye;
import com.malevolentgods.fourtwenty.tiedye.TieDye;
import com.malevolentgods.fourtwenty.tiedye.TieDyeBlockEntity;
import com.malevolentgods.fourtwenty.tiedye.TieDyeBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tie-dye's core (specs/018-tie-dye-shack FR-013, SC-003): a tie-dyed block keeps its pattern and colourway through place, mine and place. */
@GameTestHolder("fourtwenty_tests")
@PrefixGameTestTemplate(false)
public final class TieDyeGameTests {
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void tieDyedHempKeepsItsLook(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var look = new TieDye(3, "terrapin");
        ItemStack stack = ModTieDye.stack(ModTieDye.HEMP_ITEM.get(), look, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos floor = new BlockPos(2, 1, 2);
        h.setBlock(floor, Blocks.STONE);
        var abs = h.absolutePos(floor);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        var at = abs.above();
        var state = h.getLevel().getBlockState(at);
        h.assertTrue(state.is(ModTieDye.HEMP.get()) && state.getValue(TieDyeBlocks.PATTERN) == 3, "placed in its pattern: " + state);
        h.assertTrue(h.getLevel().getBlockEntity(at) instanceof TieDyeBlockEntity be && "terrapin".equals(be.colourway()), "with its colourway");
        var drops = Block.getDrops(state, h.getLevel(), at, h.getLevel().getBlockEntity(at));
        h.assertTrue(drops.size() == 1 && look.equals(drops.getFirst().get(ModDataComponents.TIE_DYE.get())), "mined, it drops its look: " + drops);
        var saved = h.getLevel().getBlockEntity(at).saveWithFullMetadata(h.getLevel().registryAccess());
        h.assertTrue("terrapin".equals(saved.getString("colourway")), "and saves it");
        h.succeed();
    }

    /** FR-013c: a 3x3 floor of one look fits as one square; break a block and the rest go back to 1x1. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void aSquareOfHempSharesOnePattern(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var look = new TieDye(3, "campfire");
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockPos floor = new BlockPos(x, 1, z);
                h.setBlock(floor, Blocks.STONE);
                var abs = h.absolutePos(floor);
                ItemStack stack = ModTieDye.stack(ModTieDye.HEMP_ITEM.get(), look, 1);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
            }
        }
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                var be = (TieDyeBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(x, 2, z)));
                int[] f = be.fits();
                h.assertTrue(f[6] == 3 && f[7] == x - 1 && f[8] == z - 1, "floor cell (" + x + "," + z + ") fits the 3x3: " + java.util.Arrays.toString(f));
            }
        }
        h.getLevel().destroyBlock(h.absolutePos(new BlockPos(2, 2, 2)), false);
        var corner = (TieDyeBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(1, 2, 1)));
        h.assertTrue(corner.fits()[6] == 1, "with the middle gone, it's 1x1 again: " + java.util.Arrays.toString(corner.fits()));
        h.succeed();
    }

    private static void place(GameTestHelper h, net.minecraft.world.entity.player.Player player, ItemStack stack, BlockPos floor) {
        h.setBlock(floor, Blocks.STONE);
        var abs = h.absolutePos(floor);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
    }

    /** FR-014: tie-dyed rugs join only rugs of their own pattern and colourway. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void tieDyedRugsJoinOnlyTheirOwnLook(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        place(h, player, ModTieDye.stack(ModTieDye.RUG_ITEM.get(), new TieDye(1, "lagoon"), 1), new BlockPos(1, 1, 2));
        place(h, player, ModTieDye.stack(ModTieDye.RUG_ITEM.get(), new TieDye(1, "lagoon"), 1), new BlockPos(2, 1, 2));
        place(h, player, ModTieDye.stack(ModTieDye.RUG_ITEM.get(), new TieDye(1, "campfire"), 1), new BlockPos(3, 1, 2));
        var a = h.getLevel().getBlockState(h.absolutePos(new BlockPos(1, 2, 2)));
        var b = h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 2, 2)));
        h.assertTrue(a.is(ModTieDye.RUG.get()) && a.getValue(com.malevolentgods.fourtwenty.block.RugBlock.EAST), "same look joins: " + a);
        h.assertTrue(b.getValue(com.malevolentgods.fourtwenty.block.RugBlock.WEST) && !b.getValue(com.malevolentgods.fourtwenty.block.RugBlock.EAST),
                "a different colourway doesn't: " + b);
        var drops = Block.getDrops(b, h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2)), h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2, 2, 2))));
        h.assertTrue(drops.size() == 1 && new TieDye(1, "lagoon").equals(drops.getFirst().get(ModDataComponents.TIE_DYE.get())), "drops its look: " + drops);
        h.succeed();
    }

    /** FR-015: a tie-dyed couch keeps its pattern and colourway, and a tie-dyed bed puts its look on both halves (the head drops it). */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void tieDyedCouchesAndBedsKeepTheirLook(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.CREATIVE);
        place(h, player, ModTieDye.stack(ModTieDye.COUCH_ITEM.get(), new TieDye(5, "sherbet"), 1), new BlockPos(1, 1, 1));
        var couch = h.getLevel().getBlockState(h.absolutePos(new BlockPos(1, 2, 1)));
        h.assertTrue(couch.is(ModTieDye.COUCH.get()) && couch.getValue(TieDyeBlocks.PATTERN) == 5, "couch in its pattern: " + couch);
        var look = new TieDye(6, "begonia");
        place(h, player, ModTieDye.stack(ModTieDye.BED_ITEMS.get("oak").get(), look, 1), new BlockPos(3, 1, 3));
        int halves = 0;
        for (var p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(2, 2, 2)), h.absolutePos(new BlockPos(4, 2, 4)))) {
            var state = h.getLevel().getBlockState(p);
            if (!state.is(ModTieDye.BEDS.get("oak").get())) continue;
            halves++;
            h.assertTrue(h.getLevel().getBlockEntity(p) instanceof TieDyeBlockEntity be && look.equals(be.look()), "both halves keep the look at " + p);
            if (state.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD) {
                var drops = Block.getDrops(state, h.getLevel(), p, h.getLevel().getBlockEntity(p));
                h.assertTrue(drops.size() == 1 && look.equals(drops.getFirst().get(ModDataComponents.TIE_DYE.get())), "the head drops the bed: " + drops);
            }
        }
        h.assertTrue(halves == 2, "a bed is two halves: " + halves);
        h.succeed();
    }

    /** FR-019b: the Dye Vat dyes a plain piece in the vials' colours and the chosen pattern, using them up. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void theDyeVatDyesWithYourVials(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var menu = new com.malevolentgods.fourtwenty.tiedye.DyeVatMenu(0, player.getInventory());
        var item = (java.util.function.Function<String, net.minecraft.world.item.Item>) id ->
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
        menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.PLAIN).set(new ItemStack(item.apply("fourtwenty:rug_natural"), 2));
        menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.VIALS).set(new ItemStack(item.apply("fourtwenty:terpene_mc_red"), 1));
        menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.VIALS + 2).set(new ItemStack(item.apply("fourtwenty:terpene_mc_blue"), 1));
        menu.clickMenuButton(player, 4);
        var out = menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.RESULT).getItem();
        h.assertTrue(out.is(ModTieDye.RUG_ITEM.get()), "a tie-dyed rug: " + out);
        var look = out.get(ModDataComponents.TIE_DYE.get());
        h.assertTrue(look != null && look.pattern() == 4 && "mc_red,mc_blue".equals(look.colourway()), "in the pattern and the vials' colours: " + look);
        var taken = menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.RESULT).remove(1);
        menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.RESULT).onTake(player, taken);
        h.assertTrue(menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.PLAIN).getItem().getCount() == 1
                && menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.VIALS).getItem().isEmpty(), "the rug and vials are used");
        h.assertTrue(menu.getSlot(com.malevolentgods.fourtwenty.tiedye.DyeVatMenu.RESULT).getItem().isEmpty(), "and no colour is left for another");
        h.succeed();
    }
}
