package mods.eln.metallurgy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * The refractory brick shells the furnace controllers check: a 3-wide, 3-deep box behind the controller, which sits
 * in the middle of the box's front wall. Every block of the box is a refractory bricks block, except the controller
 * and the hollow (air) in the middle.
 */
public final class BrickShell {
    private BrickShell() {
    }

    /** What is wrong with a shell: bricks missing (positions) and hollow blocks that are not air. */
    public record Faults(List<BlockPos> missing, List<BlockPos> blocked) {
        public boolean formed() {
            return missing.isEmpty() && blocked.isEmpty();
        }

        public int count() {
            return missing.size() + blocked.size();
        }
    }

    /** Coke oven: 3x3x3 with the controller in the middle of the front wall, one hollow block in the centre. */
    public static Faults cokeOven(Level level, BlockPos controller, Direction front) {
        return check(level, controller, front, -1, 1, 0, 0);
    }

    /** Blast furnace: 3x3 and 4 high, the controller at the bottom of the front wall, the middle column hollow (hearth
     *  and shaft, open at the top). */
    public static Faults blastFurnace(Level level, BlockPos controller, Direction front) {
        return check(level, controller, front, 0, 3, 0, 3);
    }

    /** The box from dy y0..y1 (relative to the controller); the centre column is hollow from dy h0..h1. */
    static Faults check(Level level, BlockPos controller, Direction front, int y0, int y1, int h0, int h1) {
        BlockPos centre = controller.relative(front.getOpposite());
        List<BlockPos> missing = new ArrayList<>(), blocked = new ArrayList<>();
        var bricks = Metallurgy.REFRACTORY_BRICKS.get();
        for (int dy = y0; dy <= y1; dy++)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = centre.offset(dx, dy, dz);
                    if (p.equals(controller)) continue;
                    if (dx == 0 && dz == 0 && dy >= h0 && dy <= h1) {
                        if (!level.getBlockState(p).isAir()) blocked.add(p);
                    } else if (!level.getBlockState(p).is(bricks)) missing.add(p);
                }
        return new Faults(missing, blocked);
    }
}
