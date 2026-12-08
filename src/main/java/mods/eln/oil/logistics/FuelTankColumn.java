package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * A column of fuel tanks as one tank (the fluid capability of each of its blocks): filled from the bottom up, drained
 * from the top down. Its liquid is the lowest one in it; blocks above one holding another liquid are out of reach
 * until it is emptied. Looked up afresh at each call, so tanks added or broken count at once.
 */
public final class FuelTankColumn implements IFluidHandler {
    /** Blocks of one column at most (a taller stack is seen as overlapping columns). */
    public static final int MAX_HEIGHT = 32;

    final Level level;
    final BlockPos pos;

    public FuelTankColumn(Level level, BlockPos pos) {
        this.level = level;
        this.pos = pos.immutable();
    }

    /** The column's bottom block. */
    public BlockPos bottom() {
        BlockPos p = pos;
        for (int i = 0; i < MAX_HEIGHT - 1 && level.getBlockEntity(p.below()) instanceof FuelTankEntity; i++) p = p.below();
        return p;
    }

    /** The column's blocks within reach, bottom to top. */
    List<FuelTankEntity> blocks() {
        List<FuelTankEntity> out = new ArrayList<>();
        BlockPos p = bottom();
        FluidStack fluid = FluidStack.EMPTY;
        for (int i = 0; i < MAX_HEIGHT && level.getBlockEntity(p) instanceof FuelTankEntity t; i++, p = p.above()) {
            FluidStack f = t.tank.getFluid();
            if (!f.isEmpty()) {
                if (fluid.isEmpty()) fluid = f;
                else if (!FluidStack.isSameFluidSameComponents(fluid, f)) break;
            }
            out.add(t);
        }
        return out;
    }

    static FluidStack fluidOf(List<FuelTankEntity> blocks) {
        for (FuelTankEntity t : blocks) if (!t.tank.isEmpty()) return t.tank.getFluid();
        return FluidStack.EMPTY;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        List<FuelTankEntity> b = blocks();
        FluidStack f = fluidOf(b);
        if (f.isEmpty()) return FluidStack.EMPTY;
        int n = 0;
        for (FuelTankEntity t : b) n += t.tank.getFluidAmount();
        return f.copyWithAmount(n);
    }

    @Override
    public int getTankCapacity(int tank) {
        int n = 0;
        for (FuelTankEntity t : blocks()) n += t.tank.getCapacity();
        return n;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        FluidStack f = fluidOf(blocks());
        return f.isEmpty() || FluidStack.isSameFluidSameComponents(f, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return 0;
        List<FuelTankEntity> b = blocks();
        FluidStack f = fluidOf(b);
        if (!f.isEmpty() && !FluidStack.isSameFluidSameComponents(f, resource)) return 0;
        int left = resource.getAmount();
        for (FuelTankEntity t : b) {
            if (left <= 0) break;
            left -= t.tank.fill(resource.copyWithAmount(left), action);
        }
        return resource.getAmount() - left;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return FluidStack.EMPTY;
        List<FuelTankEntity> b = blocks();
        FluidStack f = fluidOf(b);
        if (f.isEmpty() || !FluidStack.isSameFluidSameComponents(f, resource)) return FluidStack.EMPTY;
        int left = resource.getAmount();
        for (int i = b.size() - 1; i >= 0 && left > 0; i--) left -= b.get(i).tank.drain(left, action).getAmount();
        int got = resource.getAmount() - left;
        return got <= 0 ? FluidStack.EMPTY : f.copyWithAmount(got);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack f = fluidOf(blocks());
        return f.isEmpty() ? FluidStack.EMPTY : drain(f.copyWithAmount(maxDrain), action);
    }

    /** Comparator: how full the whole column is. */
    public int signal() {
        return FluidStoreEntity.signal(getFluidInTank(0).getAmount(), getTankCapacity(0));
    }

    /** Two views of one column are equal (fuel pipes don't pump a column into itself). */
    @Override
    public boolean equals(Object o) {
        return o instanceof FuelTankColumn c && c.level == level && c.bottom().equals(bottom());
    }

    @Override
    public int hashCode() {
        return bottom().hashCode();
    }
}
