package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The storage tank's liquid, in its controller block (StorageTankBlock: the middle of the bottom row). */
public class StorageTankEntity extends FluidStoreEntity {
    /** 5000 L, 5 m^3 (1 L = 1000 mB): a small fuel tank. */
    public static final int CAPACITY = 5000 * MB_PER_L;
    /** The capacity of the build that counted 1 mB as 1 L (the only one with this tank): an old save is litres. */
    public static final int OLD_LITRES = 5000;

    public StorageTankEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.STORAGE_TANK_ENTITY.get(), pos, state, CAPACITY, OLD_LITRES);
    }

    public int signal() {
        return signal(tank.getFluidAmount(), tank.getCapacity());
    }
}
