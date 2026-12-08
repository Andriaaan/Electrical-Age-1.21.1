package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A fuel barrel's tank: one liquid, any kind; the comparator reads how full it is, its sight gauge shows it. */
public class FuelBarrelEntity extends FluidStoreEntity {
    /** 256 L (1 L = 1000 mB): a 55-gallon drum is 208 L; 256 for the game. */
    public static final int CAPACITY = 256 * MB_PER_L;
    /** The capacity of the build that counted 1 mB as 1 L: anything up to it in an old save is litres. */
    public static final int OLD_LITRES = 256;

    public FuelBarrelEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.FUEL_BARREL_ENTITY.get(), pos, state, CAPACITY, OLD_LITRES);
    }

    public int signal() {
        return signal(tank.getFluidAmount(), tank.getCapacity());
    }
}
