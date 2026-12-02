package com.malevolentgods.fourtwenty.domain.tiedye;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DyeVatRulesTest {
    private static final List<String> WOODS = List.of("oak", "dark_oak");
    private static final List<String> PALETTE = List.of("mc_red", "mc_blue", "lav_pin_pin");

    @Test void itDyesThePlainNaturalPieces() {
        assertEquals(TieDyeRules.Kind.HEMP, DyeVatRules.plain("fourtwenty:natural_hemp", WOODS).kind());
        assertEquals(TieDyeRules.Kind.RUG, DyeVatRules.plain("fourtwenty:rug_natural", WOODS).kind());
        assertEquals(TieDyeRules.Kind.COUCH, DyeVatRules.plain("fourtwenty:couch_natural", WOODS).kind());
        assertEquals(new DyeVatRules.Plain(TieDyeRules.Kind.BED, "dark_oak", 1), DyeVatRules.plain("fourtwenty:dark_oak_bed", WOODS));
        assertEquals(3, DyeVatRules.plain("minecraft:white_wool", WOODS).count());
        assertNull(DyeVatRules.plain("fourtwenty:rug_mc_red", WOODS));
        assertNull(DyeVatRules.plain("fourtwenty:spruce_bed", WOODS));
    }

    @Test void theVialsMakeAColourwayInSlotOrder() {
        assertEquals("mc_blue,mc_red", DyeVatRules.colourway(Arrays.asList(null, "mc_blue", null, "mc_red"), PALETTE).id());
        assertNull(DyeVatRules.colourway(Arrays.asList(null, null, null, null), PALETTE));
        assertNull(DyeVatRules.colourway(Arrays.asList("mc_red", "not_a_colour", null, null), PALETTE));
    }
}
