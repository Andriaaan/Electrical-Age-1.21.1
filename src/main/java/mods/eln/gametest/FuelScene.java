package mods.eln.gametest;

import mods.eln.oil.Oil;
import mods.eln.oil.logistics.FluidStoreEntity;
import mods.eln.oil.logistics.FuelBarrelBlock;
import mods.eln.oil.logistics.FuelLogistics;
import mods.eln.oil.logistics.FuelPipeBlock;
import mods.eln.oil.logistics.StorageTankBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The fuel logistics scene (`/elnlab fuel x y z`, and the visual check's): along +x from the origin, a barrel of crude
 * emptied by an extracting fuel pipe into two barrels (one on a riser); a storage tank 60 % full of gasoline with
 * barrels of water and crude in front of it; an empty storage tank filled by a pipe from a barrel of diesel. The ground
 * (x -1..13, y 0..4, z -4..4 from the origin) is cleared first.
 */
public final class FuelScene {
    private FuelScene() {
    }

    public static void build(ServerLevel level, BlockPos o) {
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-1, 0, -4), o.offset(13, 4, 4))) {
            var s = level.getBlockState(p);
            if (s.getBlock() instanceof StorageTankBlock) StorageTankBlock.dropNothing(p, s);
        }
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-1, 0, -4), o.offset(13, 4, 4))) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);

        var pipe = FuelLogistics.FUEL_PIPE.get().defaultBlockState();
        var barrel = FuelLogistics.FUEL_BARREL.get().defaultBlockState();
        level.setBlock(o, barrel, 3);
        level.setBlock(o.offset(1, 0, 0), pipe.setValue(FuelPipeBlock.WEST, FuelPipeBlock.Side.EXTRACT), 3);
        for (int x = 2; x <= 4; x++) level.setBlock(o.offset(x, 0, 0), pipe, 3);
        level.setBlock(o.offset(3, 1, 0), pipe, 3);
        level.setBlock(o.offset(3, 2, 0), pipe, 3);
        level.setBlock(o.offset(5, 0, 0), barrel, 3);
        level.setBlock(o.offset(3, 3, 0), barrel, 3);
        setLiquid(level, o, Oil.CRUDE.get(), 256);

        var tank = FuelLogistics.STORAGE_TANK.get();
        tank.build(level, o.offset(9, 0, -1), Direction.WEST);
        setLiquid(level, o.offset(8, 0, -1), Oil.Cut.GASOLINE.source.get(), 3000);
        var north = barrel.setValue(FuelBarrelBlock.FACING, Direction.NORTH);
        level.setBlock(o.offset(11, 0, -3), north, 3);
        level.setBlock(o.offset(12, 0, -3), north, 3);
        setLiquid(level, o.offset(11, 0, -3), Fluids.WATER, 160);
        setLiquid(level, o.offset(12, 0, -3), Oil.CRUDE.get(), 80);

        tank.build(level, o.offset(9, 0, 3), Direction.WEST);
        level.setBlock(o.offset(10, 0, 2), pipe.setValue(FuelPipeBlock.EAST, FuelPipeBlock.Side.EXTRACT), 3);
        level.setBlock(o.offset(11, 0, 2), barrel.setValue(FuelBarrelBlock.FACING, Direction.EAST), 3);
        setLiquid(level, o.offset(11, 0, 2), Oil.Cut.DIESEL.source.get(), 256);
    }

    /** Exactly so many litres of the liquid in the fluid store at pos. */
    static void setLiquid(ServerLevel level, BlockPos pos, Fluid fluid, int litres) {
        int amount = litres * FluidStoreEntity.MB_PER_L;
        if (!(level.getBlockEntity(pos) instanceof FluidStoreEntity be)) return;
        be.tank.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        be.tank.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
    }
}
