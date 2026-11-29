package com.malevolentgods.fourtwenty.tiedye;

import com.malevolentgods.fourtwenty.domain.tiedye.SquareFit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps tie-dyed blocks' squares up to date (research R11). When one is placed, removed or recoloured, every tie-dyed block within
 * {@link SquareFit#MAX} of it is refitted in each of its three planes: 0 = a wall facing x (u = z, v = y), 1 = a wall facing z
 * (u = x, v = y), 2 = a floor (u = x, v = z). Server side; the fits travel to clients with the block entity.
 */
public final class TieDyeFits {
    private TieDyeFits() {}

    public static final int PLANES = 3;

    public static void refresh(Level level, BlockPos changed) {
        if (level == null || level.isClientSide()) return;
        refreshPinned(level, changed);
        Map<Long, String> looks = new HashMap<>();
        int r = SquareFit.MAX;
        for (BlockPos p : BlockPos.betweenClosed(changed.offset(-r, -r, -r), changed.offset(r, r, r))) {
            if (!(level.getBlockEntity(p) instanceof TieDyeBlockEntity be) || be.pinned() > 0) continue;
            String look = look(level, p, looks);
            if (look == null) continue;
            int[] fits = new int[PLANES * 3];
            for (int plane = 0; plane < PLANES; plane++) {
                final int pl = plane;
                BlockPos at = p.immutable();
                SquareFit.Fit f = SquareFit.fit((du, dv) -> look.equals(look(level, offset(at, pl, du, dv), looks)), be.square());
                fits[plane * 3] = f.n();
                fits[plane * 3 + 1] = f.i();
                fits[plane * 3 + 2] = f.j();
            }
            be.setFits(fits);
        }
    }

    /** The block {@code du, dv} along plane {@code plane} from {@code pos}. */
    public static BlockPos offset(BlockPos pos, int plane, int du, int dv) {
        return switch (plane) {
            case 0 -> pos.offset(0, dv, du);
            case 1 -> pos.offset(du, dv, 0);
            default -> pos.offset(du, 0, dv);
        };
    }

    /** A block's look without its square size: what a pinned block must share with a pinned neighbour to carry on its square. */
    private static String base(net.minecraft.world.level.block.state.BlockState state, TieDyeBlockEntity be) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()) + "|" + state.getValue(TieDyeBlocks.PATTERN) + "|" + be.colourway();
    }

    /** Pins the block at {@code pos} to squares of {@code n} (a Hippie Helper was in hand when it went down). Server side. */
    public static void pin(Level level, BlockPos pos, int n) {
        if (level == null || level.isClientSide() || !(level.getBlockEntity(pos) instanceof TieDyeBlockEntity be)) return;
        be.pin(n);
    }

    /** The most blocks one pinned group in one layer is walked for; a bigger group tiles from the corner of what was walked. */
    public static final int GROUP_LIMIT = 4096;

    /**
     * Retiles the pinned blocks around {@code changed}: in each plane, every group of connected pinned blocks of one look and one size
     * in that layer tiles its pattern in N x N squares from its low corner, so a 3 x 3 wall shows its whole pattern front and back, and a
     * 3 x 3 x 3 cube on all six sides, however it was built.
     */
    private static void refreshPinned(Level level, BlockPos changed) {
        int[][] steps = {{0, 0}, {-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int plane = 0; plane < PLANES; plane++) {
            java.util.Set<Long> done = new java.util.HashSet<>();
            for (int[] d : steps) {
                BlockPos seed = offset(changed, plane, d[0], d[1]);
                String key = pinKey(level, seed);
                if (key == null || done.contains(seed.asLong())) continue;
                java.util.List<BlockPos> group = new java.util.ArrayList<>();
                java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
                queue.add(seed.immutable());
                done.add(seed.asLong());
                int minU = Integer.MAX_VALUE, minV = Integer.MAX_VALUE;
                while (!queue.isEmpty() && group.size() < GROUP_LIMIT) {
                    BlockPos p = queue.poll();
                    group.add(p);
                    minU = Math.min(minU, u(p, plane));
                    minV = Math.min(minV, v(p, plane));
                    for (int k = 1; k < steps.length; k++) {
                        BlockPos q = offset(p, plane, steps[k][0], steps[k][1]);
                        if (!done.contains(q.asLong()) && key.equals(pinKey(level, q))) {
                            done.add(q.asLong());
                            queue.add(q);
                        }
                    }
                }
                for (BlockPos p : group) {
                    if (!(level.getBlockEntity(p) instanceof TieDyeBlockEntity be)) continue;
                    int n = be.pinned();
                    int[] cell = com.malevolentgods.fourtwenty.domain.tiedye.HippieRules.cell(u(p, plane) - minU, v(p, plane) - minV, n);
                    int[] fits = be.fits();
                    fits[plane * 3] = n;
                    fits[plane * 3 + 1] = cell[0];
                    fits[plane * 3 + 2] = cell[1];
                    be.setFits(fits);
                }
            }
        }
    }

    /** A block's place along a plane's u and v axes (see {@link #offset}). */
    private static int u(BlockPos p, int plane) { return plane == 0 ? p.getZ() : p.getX(); }

    private static int v(BlockPos p, int plane) { return plane == 2 ? p.getZ() : p.getY(); }

    /** A pinned block's look and size, or null if there's no pinned block there. */
    private static String pinKey(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof TieDyeBlockEntity be) || be.pinned() == 0) return null;
        return base(level.getBlockState(pos), be) + "|" + be.pinned();
    }

    /** A placed tie-dyed block's look as one string (block, pattern, colourway, square size), or null if there's none there. Memoised per refresh. */
    private static String look(Level level, BlockPos pos, Map<Long, String> memo) {
        long key = pos.asLong();
        if (memo.containsKey(key)) return memo.get(key);
        String out = null;
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TieDyeBlockEntity be) {
            var state = level.getBlockState(pos);
            // a pinned block keeps its own square, so it never counts towards a neighbour's
            out = be.pinned() > 0 ? null : base(state, be) + "|" + be.square();
        }
        memo.put(key, out);
        return out;
    }
}
