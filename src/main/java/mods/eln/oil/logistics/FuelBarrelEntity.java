package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A fuel barrel's tank: one liquid, any kind; the comparator reads how full it is, a gauge on its sides shows it. */
public class FuelBarrelEntity extends FluidStoreEntity {
    public static final int CAPACITY = 32000;

    public FuelBarrelEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.FUEL_BARREL_ENTITY.get(), pos, state, CAPACITY);
    }

    public int signal() {
        return signal(tank.getFluidAmount(), tank.getCapacity());
    }
}
