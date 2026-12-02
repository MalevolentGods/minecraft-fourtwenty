package com.malevolentgods.fourtwenty.compat.minecolonies.tiedye;

import com.malevolentgods.fourtwenty.compat.minecolonies.college.CollegeResearch;
import com.malevolentgods.fourtwenty.domain.tiedye.OrderQueue;
import com.malevolentgods.fourtwenty.domain.tiedye.TieDyeRules;
import com.malevolentgods.fourtwenty.tiedye.Colourways;
import com.malevolentgods.fourtwenty.tiedye.ModTieDye;
import com.malevolentgods.fourtwenty.tiedye.TieDye;
import com.minecolonies.api.colony.IColony;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Tie Dye Shack's orders, server side (contracts/orders.md): what a colony may order, adding and cancelling, what a batch uses, and
 * delivering what's dyed. Patterns come from the College's Textiles studies, colours from its Chemistry studies (017 FR-021).
 */
public final class TieDyeOrders {
    private TieDyeOrders() {}

    public static final int MAX_COUNT = 256;

    public static OrderQueue record(IColony colony) { return TieDyeSavedData.get((ServerLevel) colony.getWorld()).orders(colony.getID()); }

    /** Saves the colony's orders and refreshes every one of its Shacks' tabs (each re-sends only if it changed). */
    public static void changed(IColony colony) {
        TieDyeSavedData.get((ServerLevel) colony.getWorld()).setDirty();
        for (var b : colony.getServerBuildingManager().getBuildings().values()) {
            if (b instanceof ShackBuilding shack) shack.getModule(TieDyeRegistry.ORDERS).refresh();
        }
    }

    public static boolean patternUnlocked(IColony colony, int pattern) {
        return TieDyeRules.validPattern(pattern) && CollegeResearch.record(colony).isDone(TieDyeRules.studyFor(pattern));
    }

    public static Set<String> knownColours(IColony colony) { return CollegeResearch.knownColours(colony); }

    public static boolean colourwayOrderable(IColony colony, String colourway) {
        return Colourways.known(colourway) && Colourways.get(colourway).orderable(knownColours(colony));
    }

    /** The kinds the Shack makes so far (the rest arrive in later milestones of spec 018). */
    public static boolean available(TieDyeRules.Kind kind) { return output(kind, "oak") != null; }

    /** The plain item a kind is dyed from. */
    public static String plain(TieDyeRules.Kind kind, String wood) {
        return switch (kind) {
            case HEMP -> "fourtwenty:natural_hemp";
            case RUG -> "fourtwenty:rug_natural";
            case COUCH -> "fourtwenty:couch_natural";
            case BED -> "fourtwenty:" + (wood == null || wood.isEmpty() ? "oak" : wood) + "_bed";
            case SHIRT -> "minecraft:white_wool";
            case HELPER -> "fourtwenty:natural_hemp";
        };
    }

    /** The tie-dyed item a kind becomes, or null while that kind isn't made yet. */
    public static Item output(TieDyeRules.Kind kind, String wood) {
        return switch (kind) {
            case HEMP -> ModTieDye.HEMP_ITEM.get();
            case RUG -> ModTieDye.RUG_ITEM.get();
            case COUCH -> ModTieDye.COUCH_ITEM.get();
            case BED -> {
                var bed = ModTieDye.BED_ITEMS.get(wood == null || wood.isEmpty() ? "oak" : wood);
                yield bed == null ? null : bed.get();
            }
            case SHIRT -> ModTieDye.SHIRT.get();
            case HELPER -> ModTieDye.HIPPIE_HELPER.get();
        };
    }

    /** The highest level among the colony's Tie Dye Shacks (0 if it has none built). */
    public static int shackLevel(IColony colony) {
        int best = 0;
        for (var b : colony.getServerBuildingManager().getBuildings().values()) {
            if (b instanceof ShackBuilding shack) best = Math.max(best, shack.getBuildingLevel());
        }
        return best;
    }

    /** Whether the colony's Shack is high enough to dye a kind (hemp 1, rugs 2, couches 3, beds 4, shirts 5). */
    public static boolean levelAllows(IColony colony, TieDyeRules.Kind kind) { return shackLevel(colony) >= TieDyeRules.minLevel(kind); }

    /** Why an order was refused, or null when it was added. */
    public static String add(IColony colony, UUID by, int pattern, String colourway, TieDyeRules.Kind kind, String wood, int count) {
        boolean helper = kind == TieDyeRules.Kind.HELPER;   // a Hippie Helper has no look, so it needs no pattern or colours
        if (!helper && !patternUnlocked(colony, pattern)) return "tiedye.fourtwenty.refused.pattern";
        if (!helper && !colourwayOrderable(colony, colourway)) return "tiedye.fourtwenty.refused.colourway";
        if (kind == null || !available(kind) || count < 1 || count > MAX_COUNT) return "tiedye.fourtwenty.refused.kind";
        if (kind == TieDyeRules.Kind.BED && !com.malevolentgods.fourtwenty.registry.ModBlocks.SIDE_TABLE_WOODS.contains(wood)) return "tiedye.fourtwenty.refused.kind";
        if (!levelAllows(colony, kind)) return "tiedye.fourtwenty.refused.level";
        record(colony).add(pattern, colourway, kind, wood, count, by);
        changed(colony);
        return null;
    }

    /** Why a cancel was refused, or null when it went. Requests the Tie Dyers made for its batches are dropped. */
    public static String cancel(IColony colony, int id) {
        OrderQueue q = record(colony);
        if (q.order(id) == null) return "tiedye.fourtwenty.refused.no_order";
        boolean batched = q.batches().stream().anyMatch(b -> b.order() == id);
        if (!q.cancel(id)) return "tiedye.fourtwenty.refused.started";
        if (batched) {
            for (var b : colony.getServerBuildingManager().getBuildings().values()) {
                if (b instanceof ShackBuilding shack) for (var c : shack.getAllAssignedCitizen()) shack.cancelAllRequestsOfCitizenOrBuilding(c);
            }
        }
        changed(colony);
        return null;
    }

    /**
     * Starts a Tie Dyer's next batch: the next items of the first order nobody else is dyeing, sized by the Shack's level. Returns the
     * batch's id, or -1 if there's nothing free.
     */
    public static int startBatch(IColony colony, int level) { return startBatch(colony, level, -1); }

    /** As {@link #startBatch(IColony, int)}, for a Tie Dyer. */
    public static int startBatch(IColony colony, int level, int owner) {
        OrderQueue q = record(colony);
        OrderQueue.Order next = q.nextFree();
        if (next == null) return -1;
        int items = Math.min(q.unbatched(next.id()), TieDyeRules.batch(level, TieDyeConfig.batchScale()));
        if (items <= 0) return -1;
        int plainCount = next.kind() == TieDyeRules.Kind.SHIRT ? items * TieDyeConfig.woolPerShirt() : items;
        List<TieDyeRules.Supply> supplies = TieDyeRules.batchSupplies(Colourways.get(next.colourway()), plain(next.kind(), next.wood()), plainCount,
                TieDyeConfig.itemsPerBud());
        var batch = q.startBatch(next.id(), items, supplies, owner);
        changed(colony);
        return batch == null ? -1 : batch.id();
    }

    /**
     * The batch a Tie Dyer should work: its own; else one whose owner no longer works at a Shack (a restart, a Dyer fired); else a new
     * one. Returns its id, or -1 if there's nothing to dye.
     */
    public static int batchFor(IColony colony, int level, int citizen) {
        OrderQueue q = record(colony);
        var own = q.ownedBy(citizen);
        if (own != null) return own.id();
        java.util.Set<Integer> working = new java.util.HashSet<>();
        for (var b : colony.getServerBuildingManager().getBuildings().values()) {
            if (b instanceof ShackBuilding shack) for (var c : shack.getAllAssignedCitizen()) working.add(c.getId());
        }
        for (var b : q.batches()) {
            if (!working.contains(b.owner())) {
                q.claim(b.id(), citizen);
                changed(colony);
                return b.id();
            }
        }
        return startBatch(colony, level, citizen);
    }

    /**
     * A batch is dyed: its items go to the warehouse, spreading across squares as big as the Shack's level allows; its order moves on.
     * Returns how many were made.
     */
    public static int finishBatch(IColony colony, ShackBuilding shack, int batchId) {
        OrderQueue q = record(colony);
        var batch = q.batch(batchId);
        if (batch == null) return 0;
        OrderQueue.Order order = q.order(batch.order());
        if (order == null) return 0;
        Item out = output(order.kind(), order.wood());
        q.finishBatch(batchId);
        changed(colony);
        int square = TieDyeRules.maxSquare(shack.getBuildingLevel());
        if (out != null) deliver(colony, shack, order.kind() == TieDyeRules.Kind.HELPER ? new net.minecraft.world.item.ItemStack(out, batch.items())
                : ModTieDye.stack(out, new TieDye(order.pattern(), order.colourway(), square), batch.items()));
        return batch.items();
    }

    /** Into the warehouse closest to the Shack; what doesn't fit into the Shack for pickup; only if that's full, dropped at its door. */
    static void deliver(IColony colony, ShackBuilding shack, ItemStack stack) {
        BlockPos near = shack.getPosition();
        while (!stack.isEmpty()) {
            ItemStack part = stack.split(stack.getMaxStackSize());
            var warehouse = colony.getServerBuildingManager().getClosestWarehouseInColony(near);
            var handler = warehouse == null ? null : warehouse.getItemHandlerCap();
            if (handler != null) part = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(handler, part, false);
            if (part.isEmpty()) continue;
            var hut = shack.getItemHandlerCap();
            if (hut != null) part = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(hut, part, false);
            shack.createPickupRequest(com.minecolonies.api.colony.requestsystem.requestable.deliveryman.AbstractDeliverymanRequestable.getMaxBuildingPriority(true));
            if (!part.isEmpty()) {
                var level = colony.getWorld();
                level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, near.getX() + 0.5, near.getY() + 1, near.getZ() + 0.5, part));
            }
        }
    }
}
