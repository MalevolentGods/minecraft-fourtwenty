package com.malevolentgods.fourtwenty.domain.tiedye;

import java.util.ArrayList;
import java.util.List;

/**
 * The Dye Vat's rules (specs/018-tie-dye-shack FR-019b, research R9): which plain things it dyes and how many go into one, and the
 * colourway the vials in its four slots make. Pure and tested.
 */
public final class DyeVatRules {
    private DyeVatRules() {}

    /** A plain thing the vat dyes: its kind, its wood (beds only, else ""), and how many make one dyed thing. */
    public record Plain(TieDyeRules.Kind kind, String wood, int count) {}

    /** White wool that makes one shirt. */
    public static final int WOOL_PER_SHIRT = 3;

    /** What a plain item (by id) is to the vat, or null if it doesn't dye it. {@code woods} are the Fancy Bed woods. */
    public static Plain plain(String id, List<String> woods) {
        if (id == null) return null;
        switch (id) {
            case "fourtwenty:natural_hemp": return new Plain(TieDyeRules.Kind.HEMP, "", 1);
            case "fourtwenty:rug_natural": return new Plain(TieDyeRules.Kind.RUG, "", 1);
            case "fourtwenty:couch_natural": return new Plain(TieDyeRules.Kind.COUCH, "", 1);
            case "minecraft:white_wool": return new Plain(TieDyeRules.Kind.SHIRT, "", WOOL_PER_SHIRT);
            default: break;
        }
        for (String wood : woods) if (id.equals("fourtwenty:" + wood + "_bed")) return new Plain(TieDyeRules.Kind.BED, wood, 1);
        return null;
    }

    /**
     * The colourway of the vials in the vat's slots, in slot order (empty slots, null, are skipped; a vial that isn't one of the
     * {@code palette} colours makes none), or null with no colour in.
     */
    public static TieDyeRules.Colourway colourway(List<String> slots, List<String> palette) {
        List<String> codes = new ArrayList<>();
        for (String code : slots) {
            if (code == null) continue;
            if (!palette.contains(code)) return null;
            codes.add(code);
        }
        if (codes.isEmpty() || codes.size() > TieDyeRules.SLOTS) return null;
        return TieDyeRules.Colourway.picked(codes);
    }
}
