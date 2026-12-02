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

    @Test void aGroupTilesFromItsCorner() {
        assertArrayEquals(new int[] {0, 0}, HippieRules.cell(0, 0, 3));
        assertArrayEquals(new int[] {2, 1}, HippieRules.cell(2, 1, 3));
        // past the first square the next one starts
        assertArrayEquals(new int[] {0, 2}, HippieRules.cell(3, 2, 3));
        assertArrayEquals(new int[] {1, 0}, HippieRules.cell(5, 4, 2));
    }
}
