package com.malevolentgods.fourtwenty.domain.tiedye;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TieDyeRulesTest {
    private static final TieDyeRules.Colourway ASHTRAY = new TieDyeRules.Colourway("ashtray", List.of("mc_black", "mc_gray", "mc_white"));

    @Test
    void slotsRepeatAColourwaysColours() {
        assertEquals("mc_black", ASHTRAY.colour(0));
        assertEquals("mc_white", ASHTRAY.colour(2));
        assertEquals("mc_black", ASHTRAY.colour(3), "a three-colour colourway repeats its first in slot 4");
        assertThrows(IllegalArgumentException.class, () -> new TieDyeRules.Colourway("none", List.of()));
        var picked = TieDyeRules.Colourway.picked(List.of("mc_red", "lav_pin_pin"));
        assertEquals("mc_red,lav_pin_pin", picked.id());
        assertEquals("mc_red", picked.colour(2), "two picked colours alternate across the four slots");
    }

    @Test
    void aColourwayNeedsEveryColourResearched() {
        assertFalse(ASHTRAY.orderable(Set.of("mc_black", "mc_gray")));
        assertTrue(ASHTRAY.orderable(Set.of("mc_black", "mc_gray", "mc_white", "mc_brown")));
    }

    @Test
    void theShackGrowsByLevel() {
        assertArrayEquals(new int[] {0, 1, 1, 2, 2, 2}, java.util.stream.IntStream.rangeClosed(0, 5).map(TieDyeRules::workers).toArray());
        assertArrayEquals(new int[] {0, 4, 8, 8, 16, 16}, java.util.stream.IntStream.rangeClosed(0, 5).map(l -> TieDyeRules.batch(l, 1)).toArray());
        assertEquals(1, TieDyeRules.batch(1, 0.01), "a tiny scale still dyes one");
        assertEquals("fourtwenty:tex_crumple", TieDyeRules.studyFor(0));
        assertEquals("fourtwenty:tex_mandala", TieDyeRules.studyFor(7));
    }

    @Test
    void aBatchUsesPlainItemsABudPerColourAndABottle() {
        var supplies = TieDyeRules.batchSupplies(ASHTRAY, "fourtwenty:natural_hemp", 8, 8);
        assertEquals(List.of(new TieDyeRules.Supply("fourtwenty:natural_hemp", 8), new TieDyeRules.Supply("fourtwenty:weed_bud", 3),
                new TieDyeRules.Supply("minecraft:glass_bottle", 1)), supplies);
        assertEquals(6, TieDyeRules.batchSupplies(ASHTRAY, "x:y", 16, 8).get(1).count(), "a bud per colour per 8 items");
    }

    @Test
    void twoDyersWorkSideBySideAndAnOrderWithSuppliesInStays() {
        var q = new OrderQueue();
        var by = UUID.randomUUID();
        var a = q.add(0, "ashtray", TieDyeRules.Kind.HEMP, null, 12, by);
        var b = q.add(3, "campfire", TieDyeRules.Kind.RUG, null, 4, by);
        var hemp = TieDyeRules.batchSupplies(ASHTRAY, "fourtwenty:natural_hemp", 8, 8);
        var first = q.startBatch(q.nextFree().id(), 8, hemp);
        assertEquals(a.id(), first.order());
        var second = q.startBatch(q.nextFree().id(), 8, hemp);
        assertEquals(a.id(), second.order(), "the second Dyer takes the rest of the same order");
        assertEquals(4, second.items(), "12 ordered, 8 in the first batch");
        var third = q.startBatch(q.nextFree().id(), 8, hemp);
        assertEquals(b.id(), third.order(), "then the next order");
        assertNull(q.nextFree(), "everything is covered");
        assertTrue(q.cancel(b.id()), "nothing delivered to its batch yet: it can go, batch and all");
        assertNull(q.batch(third.id()));
        q.deliver(first.id(), 0, 2);
        assertFalse(q.cancel(a.id()), "supplies in one of its batches: it stays");
        assertEquals(6, first.supplies().get(0).count() - q.batch(first.id()).delivered().get(0));
        assertEquals(8, q.finishBatch(first.id()).made());
        assertEquals(a.id(), q.head().id(), "12 ordered, 8 made");
        q.finishBatch(second.id());
        assertNull(q.head(), "done and gone");
        assertEquals(12, q.totalMade());
    }

    @Test
    void theShackGrowsKindsAndSquaresByLevel() {
        assertEquals(1, TieDyeRules.minLevel(TieDyeRules.Kind.HEMP));
        assertEquals(5, TieDyeRules.minLevel(TieDyeRules.Kind.SHIRT));
        assertEquals(1, TieDyeRules.minLevel(TieDyeRules.Kind.HELPER));
        assertArrayEquals(new int[] {2, 3, 4, 5, 5}, java.util.stream.IntStream.rangeClosed(1, 5).map(TieDyeRules::maxSquare).toArray());
        var five = square(0, 0, 5);
        assertEquals(SquareFit.Fit.ONE, SquareFit.fit((du, dv) -> five.contains((2 + du) + "," + (2 + dv)), 3), "a 3x3-dyed block won't spread 5x5");
        var three = square(0, 0, 3);
        assertEquals(new SquareFit.Fit(3, 1, 1), SquareFit.fit((du, dv) -> three.contains((1 + du) + "," + (1 + dv)), 3));
    }

    private static SquareFit.Fit fitAt(java.util.Set<String> cells, int u, int v) {
        return SquareFit.fit((du, dv) -> cells.contains((u + du) + "," + (v + dv)));
    }

    private static java.util.Set<String> square(int u0, int v0, int n) {
        var out = new java.util.HashSet<String>();
        for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) out.add((u0 + a) + "," + (v0 + b));
        return out;
    }

    @Test
    void anIsolatedSquareSharesOnePattern() {
        var three = square(10, 20, 3);
        assertEquals(new SquareFit.Fit(3, 0, 0), fitAt(three, 10, 20));
        assertEquals(new SquareFit.Fit(3, 2, 1), fitAt(three, 12, 21));
        var five = square(0, 0, 5);
        assertEquals(new SquareFit.Fit(5, 4, 4), fitAt(five, 4, 4));
        assertEquals(SquareFit.Fit.ONE, fitAt(java.util.Set.of("0,0"), 0, 0), "a lone block is 1x1");
    }

    @Test
    void anythingButAnIsolatedSquareIsOneByOne() {
        var row = new java.util.HashSet<>(java.util.Set.of("0,0", "1,0", "2,0"));
        assertEquals(SquareFit.Fit.ONE, fitAt(row, 1, 0), "a row isn't a square");
        var bumped = square(0, 0, 3);
        bumped.add("3,1");
        assertEquals(SquareFit.Fit.ONE, fitAt(bumped, 1, 1), "a square with a block of the look touching its side isn't");
        var six = square(0, 0, 6);
        assertEquals(SquareFit.Fit.ONE, fitAt(six, 2, 2), "6x6 is past the biggest square");
        var corner = square(0, 0, 2);
        corner.add("2,2");
        assertEquals(new SquareFit.Fit(2, 1, 1), fitAt(corner, 1, 1), "a block touching only a corner doesn't spoil it");
    }
}
