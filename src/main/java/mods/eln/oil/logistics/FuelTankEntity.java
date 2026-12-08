package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * One block of a fuel tank column: its own share of the liquid. Every {@link #SETTLE_TICKS} ticks it lets its liquid
 * down into the block below while that one has room for it, so a column stays full from the bottom.
 */
public class FuelTankEntity extends FluidStoreEntity {
    public static final int CAPACITY = 64000, SETTLE_TICKS = 10, SETTLE_MB = 8000;

    public FuelTankEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.FUEL_TANK_ENTITY.get(), pos, state, CAPACITY);
    }

    @Override
    void serverTick() {
        if (!tank.isEmpty() && level.getGameTime() % SETTLE_TICKS == Math.floorMod(worldPosition.getY(), SETTLE_TICKS)
            && level.getBlockEntity(worldPosition.below()) instanceof FuelTankEntity below) {
            FluidStack f = tank.getFluid();
            int n = below.tank.fill(f.copyWithAmount(Math.min(SETTLE_MB, f.getAmount())), IFluidHandler.FluidAction.SIMULATE);
            if (n > 0) below.tank.fill(tank.drain(n, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
        }
        super.serverTick();
    }
}
