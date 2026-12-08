package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A fuel barrel's tank: one liquid, any kind; the comparator reads how full it is, its sight gauge shows it. */
public class FuelBarrelEntity extends FluidStoreEntity {
    /** Litres (1 mB = 1 L): a 55-gallon drum is 208 L; 256 for the game. */
    public static final int CAPACITY = 256;

    public FuelBarrelEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.FUEL_BARREL_ENTITY.get(), pos, state, CAPACITY);
    }

    public int signal() {
        return signal(tank.getFluidAmount(), tank.getCapacity());
    }
}
