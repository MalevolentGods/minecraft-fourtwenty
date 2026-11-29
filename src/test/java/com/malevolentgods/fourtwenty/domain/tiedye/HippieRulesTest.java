package com.malevolentgods.fourtwenty.domain.tiedye;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HippieRulesTest {
    @Test void scrollingWrapsBetweenOneAndFive() {
        assertEquals(3, HippieRules.scroll(2, 1));
        assertEquals(1, HippieRules.scroll(5, 1));
        assertEquals(5, HippieRules.scroll(1, -1));
        assertEquals(4, HippieRules.scroll(9, -1));
    }

    @Test void theSquareNeverOutgrowsTheBlocks() {
        assertEquals(3, HippieRules.laid(5, 3));
        assertEquals(2, HippieRules.laid(2, 5));
        assertEquals(1, HippieRules.laid(4, 0));
    }

    @Test void aSquareHasNTimesNCells() {
        assertEquals(25, HippieRules.cells(5).size());
        assertEquals(HippieRules.needed(3), HippieRules.cells(3).size());
        assertEquals(2, HippieRules.cells(3).get(5)[0]);
        assertEquals(1, HippieRules.cells(3).get(5)[1]);
    }
}
