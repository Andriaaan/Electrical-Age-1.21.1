package mods.eln.transfer;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** A fluid with its components, without an amount. */
public final class FluidResource implements Resource {
    public static final FluidResource EMPTY = new FluidResource(FluidStack.EMPTY);

    /** One mB of the fluid, never mutated. */
    private final FluidStack stack;

    private FluidResource(FluidStack stack) {
        this.stack = stack;
    }

    public static FluidResource of(FluidStack stack) {
        return stack.isEmpty() ? EMPTY : new FluidResource(stack.copyWithAmount(1));
    }

    public static FluidResource of(Fluid fluid) {
        return fluid == null || fluid == Fluids.EMPTY ? EMPTY : new FluidResource(new FluidStack(fluid, 1));
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    public Fluid getFluid() {
        return stack.getFluid();
    }

    public DataComponentPatch getComponentsPatch() {
        return stack.getComponentsPatch();
    }

    public boolean matches(FluidStack other) {
        return isEmpty() ? other.isEmpty() : FluidStack.isSameFluidSameComponents(stack, other);
    }

    public FluidStack toStack(int amount) {
        return isEmpty() || amount <= 0 ? FluidStack.EMPTY : stack.copyWithAmount(amount);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FluidResource r && (r.isEmpty() ? isEmpty() : matches(r.stack));
    }

    @Override
    public int hashCode() {
        return isEmpty() ? 0 : FluidStack.hashFluidAndComponents(stack);
    }

    @Override
    public String toString() {
        return isEmpty() ? "FluidResource[empty]" : "FluidResource[" + stack.getFluid() + "]";
    }
}
