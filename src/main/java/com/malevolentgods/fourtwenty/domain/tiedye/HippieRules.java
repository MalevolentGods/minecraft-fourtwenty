package com.malevolentgods.fourtwenty.domain.tiedye;

/**
 * The Hippie Helper's rules (specs/018-tie-dye-shack): a tie-dyed block placed while the Helper is in hand is pinned to the Helper's
 * square size, 1 to {@link SquareFit#MAX} (never bigger than the block is dyed to spread across), instead of fitting itself to its
 * neighbours. A pinned block next to a pinned block of the same look and size carries on that block's square, so a whole wall tiles
 * with N x N repeats; one with no such neighbour starts a square of its own. Pure and tested.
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

    /** The size a block is pinned to: the Helper's size, capped by the block's own square. */
    public static int pinned(int size, int blocksSquare) { return Math.min(clamp(size), clamp(blocksSquare)); }

    /**
     * A block's cell carried on from a pinned neighbour {@code (du, dv)} away along the plane whose cell is {@code (ni, nj)}, in squares
     * of {@code n}.
     */
    public static int[] carryOn(int n, int ni, int nj, int du, int dv) {
        return new int[] {Math.floorMod(ni - du, n), Math.floorMod(nj - dv, n)};
    }

    /**
     * A block's cell along one axis when it starts a square: the corner the square grows away from. {@code grows} is +1 when the square
     * should grow up the axis from this block (the placer's right, up, or away), -1 when down it.
     */
    public static int start(int n, int grows) { return grows >= 0 ? 0 : n - 1; }
}
