package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** A fuel barrel's tank: one liquid, any kind; the comparator reads how full it is. */
public class FuelBarrelEntity extends BlockEntity {
    public static final int CAPACITY = 32000;

    public final FluidTank tank = new FluidTank(CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            if (level != null && !level.isClientSide()) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    };

    public FuelBarrelEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.FUEL_BARREL_ENTITY.get(), pos, state);
    }

    /** Comparator: 0 empty, 1 with anything in it, 15 full. */
    public int signal() {
        int n = tank.getFluidAmount();
        return n <= 0 ? 0 : 1 + (int) Math.floor(14.0 * n / tank.getCapacity());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
    }

    /** Broken: the contents go with the item (loot table copy_components eln:fluid). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!tank.isEmpty()) components.set(FuelLogistics.FLUID.get(), SimpleFluidContent.copyOf(tank.getFluid()));
    }

    /** Placed: the item's contents fill the tank. */
    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput components) {
        super.applyImplicitComponents(components);
        tank.setFluid(components.getOrDefault(FuelLogistics.FLUID.get(), SimpleFluidContent.EMPTY).copy());
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("tank");
    }
}
