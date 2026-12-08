package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The storage tank's liquid, in its controller block (StorageTankBlock: the middle of the bottom row). */
public class StorageTankEntity extends FluidStoreEntity {
    /** Litres (1 mB = 1 L): 5 m^3, a small fuel tank. */
    public static final int CAPACITY = 5000;

    public StorageTankEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.STORAGE_TANK_ENTITY.get(), pos, state, CAPACITY);
    }

    public int signal() {
        return signal(tank.getFluidAmount(), tank.getCapacity());
    }
}
