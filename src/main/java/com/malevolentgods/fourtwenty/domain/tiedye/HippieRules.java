package com.malevolentgods.fourtwenty.domain.tiedye;

/**
 * The Hippie Helper's rules (specs/018-tie-dye-shack): a tie-dyed block placed while the Helper is in hand is pinned to the Helper's
 * square size, 1 to {@link SquareFit#MAX} (never bigger than the block is dyed to spread across), instead of fitting itself to its
 * neighbours. In each layer, a group of joined pinned blocks of one look and size tiles in N x N squares from its low corner, on every
 * side alike. Pure and tested.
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
     * A pinned block's cell in its square, {@code (du, dv)} blocks along a layer from the low corner of the group of pinned blocks it's
     * joined to: the group tiles in squares of {@code n} from that corner.
     */
    public static int[] cell(int du, int dv, int n) { return new int[] {Math.floorMod(du, n), Math.floorMod(dv, n)}; }
}
