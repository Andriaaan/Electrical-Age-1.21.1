package mods.eln.gametest.cases;

import mods.eln.gametest.TestCase;
import mods.eln.gametest.TestContext;
import mods.eln.oil.Oil;
import mods.eln.oil.logistics.FuelBarrelEntity;
import mods.eln.oil.logistics.FuelLogistics;
import mods.eln.oil.logistics.FuelPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;

/** Fuel pipes and fuel barrels: liquids EA's fluid core does not carry (crude, its cuts) between tanks and machines. */
public final class FuelLogisticsCases {
    private FuelLogisticsCases() {
    }

    public static void addTo(List<TestCase> cases) {
        cases.add(new BarrelToBarrel());
        cases.add(new PumpToColumn());
        cases.add(new BarrelKeepsContents());
        cases.add(new OffSide());
    }

    static FuelBarrelEntity barrel(TestContext ctx, BlockPos p, FluidStack fill) {
        ctx.level().setBlock(p, FuelLogistics.FUEL_BARREL.get().defaultBlockState(), 3);
        var be = (FuelBarrelEntity) ctx.level().getBlockEntity(p);
        if (!fill.isEmpty()) be.tank.fill(fill, IFluidHandler.FluidAction.EXECUTE);
        return be;
    }

    /** A fuel pipe at p; extract: the side towards that block set to extract. */
    static void pipe(TestContext ctx, BlockPos p, BlockPos extract) {
        BlockState s = FuelLogistics.FUEL_PIPE.get().defaultBlockState();
        if (extract != null) {
            Direction d = Direction.fromDelta(extract.getX() - p.getX(), extract.getY() - p.getY(), extract.getZ() - p.getZ());
            s = s.setValue(FuelPipeBlock.prop(d), FuelPipeBlock.Side.EXTRACT);
        }
        ctx.level().setBlock(p, s, 3);
    }

    /**
     * Barrel (10 B of crude), three fuel pipes, barrel: the first pipe extracts; in 5 s it moves 100 mB a tick, all of
     * it into the far barrel, nothing lost.
     */
    static final class BarrelToBarrel implements TestCase {
        FuelBarrelEntity a, b;

        public String id() {
            return "fuel_pipe_barrel_to_barrel";
        }

        public int ticks() {
            return 100;
        }

        public void build(TestContext ctx) {
            a = barrel(ctx, ctx.at(1, 1, 1), new FluidStack(Oil.CRUDE.get(), 10000));
            pipe(ctx, ctx.at(2, 1, 1), ctx.at(1, 1, 1));
            pipe(ctx, ctx.at(3, 1, 1), null);
            pipe(ctx, ctx.at(4, 1, 1), null);
            b = barrel(ctx, ctx.at(5, 1, 1), FluidStack.EMPTY);
        }

        public void measure(TestContext ctx) {
            int na = a.tank.getFluidAmount(), nb = b.tank.getFluidAmount();
            ctx.line("fuel pipe: barrel " + na + " mB -> barrel " + nb + " mB, pipe " + ctx.level().getBlockState(ctx.at(2, 1, 1)));
            ctx.check("fuel pipe: crude went from barrel to barrel", nb >= 5000 && b.tank.getFluid().is(Oil.CRUDE.get()), nb + " mB");
            ctx.check("fuel pipe: nothing lost on the way", na + nb == 10000, (na + nb) + " mB");
        }
    }

    /** An oil pump's tank of crude, a fuel pipe extracting from it, a fractionating column base: the base fills. */
    static final class PumpToColumn implements TestCase {
        mods.eln.oil.OilPumpElement pump;
        mods.eln.oil.ColumnBaseElement base;

        public String id() {
            return "fuel_pipe_pump_to_column";
        }

        public int width() {
            return 6;
        }

        public int ticks() {
            return 60;
        }

        public void build(TestContext ctx) {
            Wp10aCases.Layout l = new Wp10aCases.Layout(ctx, width());
            pump = (mods.eln.oil.OilPumpElement) l.device(0 + (81 << 6), 1, 1);
            base = (mods.eln.oil.ColumnBaseElement) l.device(0 + (83 << 6), 3, 1);
            pump.tank.fill(new FluidStack(Oil.CRUDE.get(), 3000), true);
            pipe(ctx, ctx.at(2, 1, 1), ctx.at(1, 1, 1));
        }

        public void measure(TestContext ctx) {
            ctx.line("fuel pipe: pump " + pump.tank.getFluidAmount() + " mB, column base " + base.getWaila());
            ctx.check("fuel pipe: the pump's crude went into the column base", base.tanks.crude() >= 1000, base.tanks.crude() + " mB");
            ctx.check("fuel pipe: nothing lost on the way", base.tanks.crude() + pump.tank.getFluidAmount() == 3000,
                (base.tanks.crude() + pump.tank.getFluidAmount()) + " mB");
        }
    }

    /** A barrel of 5 B of water broken drops itself with the water in it (loot table copy_components). */
    static final class BarrelKeepsContents implements TestCase {
        int dropped = -1;

        public String id() {
            return "fuel_barrel_keeps_contents";
        }

        public int ticks() {
            return 5;
        }

        public void build(TestContext ctx) {
            BlockPos p = ctx.at(2, 1, 1);
            barrel(ctx, p, new FluidStack(Fluids.WATER, 5000));
            ctx.level().destroyBlock(p, true);
            for (ItemEntity e : ctx.level().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(2))) {
                if (!e.getItem().is(FuelLogistics.FUEL_BARREL_ITEM.get())) continue;
                var f = e.getItem().getOrDefault(FuelLogistics.FLUID.get(), SimpleFluidContent.EMPTY);
                if (f.is(Fluids.WATER)) dropped = f.getAmount();
                e.discard();
            }
        }

        public void measure(TestContext ctx) {
            ctx.check("fuel barrel: broken, it drops with its water", dropped == 5000, dropped + " mB");
        }
    }

    /** A side turned off between two pipes splits the network: nothing gets past it. */
    static final class OffSide implements TestCase {
        FuelBarrelEntity b;

        public String id() {
            return "fuel_pipe_off_side";
        }

        public int ticks() {
            return 60;
        }

        public void build(TestContext ctx) {
            barrel(ctx, ctx.at(1, 1, 1), new FluidStack(Oil.CRUDE.get(), 4000));
            pipe(ctx, ctx.at(2, 1, 1), ctx.at(1, 1, 1));
            ctx.level().setBlock(ctx.at(3, 1, 1), FuelLogistics.FUEL_PIPE.get().defaultBlockState()
                .setValue(FuelPipeBlock.prop(Direction.fromDelta(-1, 0, 0)), FuelPipeBlock.Side.DISABLED), 3);
            b = barrel(ctx, ctx.at(4, 1, 1), FluidStack.EMPTY);
        }

        public void measure(TestContext ctx) {
            ctx.check("fuel pipe: nothing past a side turned off", b.tank.isEmpty(), b.tank.getFluidAmount() + " mB");
        }
    }
}
