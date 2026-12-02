package com.malevolentgods.fourtwenty.domain.tiedye;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A colony's tie-dye orders (contracts/orders.md), worked in order. Each Tie Dyer works one batch at a time: the next items of the
 * first order not already covered by another Dyer's batch, so two Dyers dye side by side (data-model.md). A batch's supplies are fixed
 * when it starts and delivered line by line. Pure and tested.
 */
public final class OrderQueue {
    /** One order. {@code wood} names a bed's wood, otherwise empty. */
    public record Order(int id, int pattern, String colourway, TieDyeRules.Kind kind, String wood, int count, int made, UUID by) {
        public int left() { return count - made; }
    }

    /**
     * One Tie Dyer's batch: {@code items} of order {@code order}, its supplies line by line with how much of each is in, and its
     * {@code owner} (the Tie Dyer's citizen id, -1 for none), kept so a restart or a new hire picks it back up.
     */
    public record Batch(int id, int order, int items, List<TieDyeRules.Supply> supplies, List<Integer> delivered, int owner) {
        public Batch {
            supplies = List.copyOf(supplies);
            delivered = new ArrayList<>(delivered);
        }

        public List<TieDyeRules.Supply> missing() {
            List<TieDyeRules.Supply> out = new ArrayList<>();
            for (int i = 0; i < supplies.size(); i++) {
                int left = supplies.get(i).count() - delivered.get(i);
                if (left > 0) out.add(new TieDyeRules.Supply(supplies.get(i).item(), left));
            }
            return out;
        }

        public boolean underWay() {
            for (int d : delivered) if (d > 0) return true;
            return false;
        }

        @Override public List<Integer> delivered() { return List.copyOf(delivered); }
    }

    private final List<Order> orders = new ArrayList<>();
    private final Map<Integer, Batch> batches = new LinkedHashMap<>();
    private int nextId = 1, nextBatch = 1;
    private long totalMade;

    public List<Order> orders() { return Collections.unmodifiableList(orders); }

    public Order head() { return orders.isEmpty() ? null : orders.getFirst(); }

    public Order order(int id) {
        for (Order o : orders) if (o.id() == id) return o;
        return null;
    }

    public Batch batch(int id) { return batches.get(id); }

    public List<Batch> batches() { return List.copyOf(batches.values()); }

    public long totalMade() { return totalMade; }

    public int nextId() { return nextId; }

    public int nextBatch() { return nextBatch; }

    public Order add(int pattern, String colourway, TieDyeRules.Kind kind, String wood, int count, UUID by) {
        Order o = new Order(nextId++, pattern, colourway, kind, wood == null ? "" : wood, count, 0, by);
        orders.add(o);
        return o;
    }

    /** Items of an order not yet made and not in anyone's batch. */
    public int unbatched(int order) {
        Order o = order(order);
        if (o == null) return 0;
        int inBatches = 0;
        for (Batch b : batches.values()) if (b.order() == order) inBatches += b.items();
        return Math.max(0, o.left() - inBatches);
    }

    /** The first order with items nobody is dyeing yet, or null. */
    public Order nextFree() {
        for (Order o : orders) if (unbatched(o.id()) > 0) return o;
        return null;
    }

    /** Whether any of an order's batches has supplies in it (then it can't be cancelled). */
    public boolean underWay(int order) {
        for (Batch b : batches.values()) if (b.order() == order && b.underWay()) return true;
        return false;
    }

    /** Cancels an order and its batches, unless one has supplies in it. Returns whether it went. */
    public boolean cancel(int id) {
        if (order(id) == null || underWay(id)) return false;
        orders.removeIf(o -> o.id() == id);
        batches.values().removeIf(b -> b.order() == id);
        return true;
    }

    /** Starts a batch of up to {@code items} of an order; returns it, or null if the order has nothing left to batch. */
    public Batch startBatch(int order, int items, List<TieDyeRules.Supply> supplies) { return startBatch(order, items, supplies, -1); }

    /** As {@link #startBatch(int, int, List)}, owned by a Tie Dyer. */
    public Batch startBatch(int order, int items, List<TieDyeRules.Supply> supplies, int owner) {
        int free = unbatched(order);
        if (free <= 0 || items <= 0) return null;
        List<Integer> none = new ArrayList<>();
        for (int i = 0; i < supplies.size(); i++) none.add(0);
        Batch b = new Batch(nextBatch++, order, Math.min(items, free), supplies, none, owner);
        batches.put(b.id(), b);
        return b;
    }

    public void deliver(int batch, int line, int count) {
        Batch b = batches.get(batch);
        if (b == null || line < 0 || line >= b.supplies().size()) return;
        List<Integer> d = new ArrayList<>(b.delivered());
        d.set(line, Math.min(b.supplies().get(line).count(), d.get(line) + Math.max(0, count)));
        batches.put(batch, new Batch(b.id(), b.order(), b.items(), b.supplies(), d, b.owner()));
    }

    /** Every batch's missing supplies together (what the Shack keeps). */
    public List<TieDyeRules.Supply> missing() {
        List<TieDyeRules.Supply> out = new ArrayList<>();
        for (Batch b : batches.values()) out.addAll(b.missing());
        return out;
    }

    /** A batch is dyed: its order counts the items made, and leaves the queue when it's complete. Returns the order as it stood. */
    public Order finishBatch(int batch) {
        Batch b = batches.remove(batch);
        if (b == null) return null;
        Order o = order(b.order());
        if (o == null) return null;
        Order done = new Order(o.id(), o.pattern(), o.colourway(), o.kind(), o.wood(), o.count(), Math.min(o.count(), o.made() + b.items()), o.by());
        totalMade += done.made() - o.made();
        int at = orders.indexOf(o);
        if (done.left() <= 0) orders.remove(at);
        else orders.set(at, done);
        return done;
    }

    /** The batch a Tie Dyer owns, or null. */
    public Batch ownedBy(int owner) {
        for (Batch b : batches.values()) if (b.owner() == owner) return b;
        return null;
    }

    /** Hands a batch to a Tie Dyer (one whose Dyer left, or that nobody owned). */
    public void claim(int batch, int owner) {
        Batch b = batches.get(batch);
        if (b != null) batches.put(batch, new Batch(b.id(), b.order(), b.items(), b.supplies(), b.delivered(), owner));
    }

    /** Drops a batch without making anything (its Tie Dyer left); its items go back to being free. */
    public void dropBatch(int batch) { batches.remove(batch); }

    /** Restores a saved queue. */
    public void restore(List<Order> saved, int next, List<Batch> savedBatches, int nextB, long made) {
        orders.clear();
        orders.addAll(saved);
        batches.clear();
        for (Batch b : savedBatches) if (order(b.order()) != null) batches.put(b.id(), b);
        nextId = Math.max(next, saved.stream().mapToInt(Order::id).max().orElse(0) + 1);
        nextBatch = Math.max(nextB, savedBatches.stream().mapToInt(Batch::id).max().orElse(0) + 1);
        totalMade = made;
    }
}
