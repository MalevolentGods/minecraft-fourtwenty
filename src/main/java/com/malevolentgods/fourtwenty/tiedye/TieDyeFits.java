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
    public static void pin(Level level, BlockPos pos, int n, net.minecraft.core.Direction facing) {
        if (level == null || level.isClientSide() || !(level.getBlockEntity(pos) instanceof TieDyeBlockEntity be)) return;
        be.pin(n, pinnedFits(level, pos, base(level.getBlockState(pos), be), n, facing));
    }

    /**
     * The fits a block of look {@code base} pinned to squares of {@code n} at {@code pos} takes: in each plane, it carries on the square of
     * a pinned neighbour of the same look and size, or starts one that grows to the placer's right and up (on a floor, right and away).
     */
    public static int[] pinnedFits(Level level, BlockPos pos, String base, int n, net.minecraft.core.Direction facing) {
        var right = facing.getClockWise();
        int[] fits = new int[PLANES * 3];
        int[][] steps = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int plane = 0; plane < PLANES; plane++) {
            int[] cell = null;
            for (int[] d : steps) {
                BlockPos at = offset(pos, plane, d[0], d[1]);
                if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof TieDyeBlockEntity other) || other.pinned() != n) continue;
                if (!base.equals(base(level.getBlockState(at), other))) continue;
                int[] f = other.fits();
                cell = com.malevolentgods.fourtwenty.domain.tiedye.HippieRules.carryOn(n, f[plane * 3 + 1], f[plane * 3 + 2], d[0], d[1]);
                break;
            }
            if (cell == null) {
                int uGrows = plane == 0 ? (right.getAxis() == net.minecraft.core.Direction.Axis.Z ? right.getStepZ() : facing.getStepZ())
                        : (right.getAxis() == net.minecraft.core.Direction.Axis.X ? right.getStepX() : facing.getStepX());
                int vGrows = plane < 2 ? 1 : (facing.getAxis() == net.minecraft.core.Direction.Axis.Z ? facing.getStepZ() : right.getStepZ());
                cell = new int[] {com.malevolentgods.fourtwenty.domain.tiedye.HippieRules.start(n, uGrows),
                        com.malevolentgods.fourtwenty.domain.tiedye.HippieRules.start(n, vGrows)};
            }
            fits[plane * 3] = n;
            fits[plane * 3 + 1] = cell[0];
            fits[plane * 3 + 2] = cell[1];
        }
        return fits;
    }

    /** The look string {@link #pinnedFits} matches on, for an item about to be placed. */
    public static String base(net.minecraft.world.level.block.Block block, int pattern, String colourway) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block) + "|" + pattern + "|" + colourway;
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
