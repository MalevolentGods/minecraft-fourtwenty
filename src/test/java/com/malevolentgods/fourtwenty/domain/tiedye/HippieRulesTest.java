package com.malevolentgods.fourtwenty.domain.tiedye;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class HippieRulesTest {
    @Test void scrollingWrapsBetweenOneAndFive() {
        assertEquals(3, HippieRules.scroll(2, 1));
        assertEquals(1, HippieRules.scroll(5, 1));
        assertEquals(5, HippieRules.scroll(1, -1));
        assertEquals(4, HippieRules.scroll(9, -1));
    }

    @Test void aPinNeverOutgrowsTheBlock() {
        assertEquals(3, HippieRules.pinned(5, 3));
        assertEquals(2, HippieRules.pinned(2, 5));
        assertEquals(1, HippieRules.pinned(4, 0));
    }

    @Test void aBlockCarriesOnItsNeighboursSquare() {
        // the neighbour one step up the u axis is cell (1, 0): this block is (0, 0)
        assertArrayEquals(new int[] {0, 0}, HippieRules.carryOn(2, 1, 0, 1, 0));
        // past the square's edge the next square starts: neighbour below at (2, 2) of 3, this block is (2, 0)
        assertArrayEquals(new int[] {2, 0}, HippieRules.carryOn(3, 2, 2, 0, -1));
        // and the other way: neighbour up the u axis at (0, 1), this block is the last column of the square before
        assertArrayEquals(new int[] {3, 1}, HippieRules.carryOn(4, 0, 1, 1, 0));
    }

    @Test void aFreshSquareGrowsAwayFromItsFirstBlock() {
        assertEquals(0, HippieRules.start(4, 1));
        assertEquals(3, HippieRules.start(4, -1));
        assertEquals(0, HippieRules.start(1, -1));
    }
}
