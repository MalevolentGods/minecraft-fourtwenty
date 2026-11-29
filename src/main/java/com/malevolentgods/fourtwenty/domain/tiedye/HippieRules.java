package com.malevolentgods.fourtwenty.domain.tiedye;

import java.util.ArrayList;
import java.util.List;

/**
 * The Hippie Helper's rules (specs/018-tie-dye-shack): it lays tie-dyed blocks as an N x N square, N from 1 to {@link SquareFit#MAX}, never
 * bigger than the blocks in hand are dyed to spread across. Pure and tested.
 */
public final class HippieRules {
    private HippieRules() {}

    /** The size a Helper starts at. */
    public static final int START = 2;

    /** A size kept between 1 and {@link SquareFit#MAX}. */
    public static int clamp(int size) { return Math.max(1, Math.min(SquareFit.MAX, size)); }

    /** The size after a scroll of {@code steps} (positive grows), wrapping round at either end. */
    public static int scroll(int size, int steps) {
        return Math.floorMod(clamp(size) - 1 + steps, SquareFit.MAX) + 1;
    }

    /** The square the Helper lays: its chosen size, capped by the blocks' own square. */
    public static int laid(int size, int blocksSquare) { return Math.min(clamp(size), clamp(blocksSquare)); }

    /** Blocks a square of side {@code n} takes. */
    public static int needed(int n) { return n * n; }

    /** A square's cells as (u, v) steps from its starting corner, row by row. */
    public static List<int[]> cells(int n) {
        List<int[]> out = new ArrayList<>();
        for (int v = 0; v < n; v++) for (int u = 0; u < n; u++) out.add(new int[] {u, v});
        return out;
    }
}
