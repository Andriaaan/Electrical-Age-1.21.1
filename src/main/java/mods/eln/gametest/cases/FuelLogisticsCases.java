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

/** Fuel pipes, fuel barrels and storage tanks: liquids EA's fluid core does not carry (crude, its cuts) between tanks and machines. */
public final class FuelLogisticsCases {
    private FuelLogisticsCases() {
    }

    public static void addTo(List<TestCase> cases) {
        cases.add(new BarrelToBarrel());
        cases.add(new PumpToColumn());
        cases.add(new BarrelKeepsContents());
        cases.add(new OldTankLoads());
        cases.add(new OffSide());
        cases.add(new StorageTank());
        cases.add(new StorageTankBreaks());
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
     * Barrel (50 L of crude, 50000 mB), three fuel pipes, barrel: the first pipe extracts; it all goes into the far barrel,
     * nothing lost.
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
            a = barrel(ctx, ctx.at(1, 1, 1), new FluidStack(Oil.CRUDE.get(), 50_000));
            pipe(ctx, ctx.at(2, 1, 1), ctx.at(1, 1, 1));
            pipe(ctx, ctx.at(3, 1, 1), null);
            pipe(ctx, ctx.at(4, 1, 1), null);
            b = barrel(ctx, ctx.at(5, 1, 1), FluidStack.EMPTY);
        }

        public void measure(TestContext ctx) {
            int na = a.tank.getFluidAmount(), nb = b.tank.getFluidAmount();
            ctx.line("fuel pipe: barrel " + na + " mB -> barrel " + nb + " mB, pipe " + ctx.level().getBlockState(ctx.at(2, 1, 1)));
            ctx.check("fuel pipe: crude went from barrel to barrel", nb == 50_000 && b.tank.getFluid().is(Oil.CRUDE.get()), nb + " mB");
            ctx.check("fuel pipe: nothing lost on the way", na + nb == 50_000, (na + nb) + " mB");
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

    /** A barrel of 150 L of water broken drops itself with the water in it (loot table copy_components, eln:liquid). */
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
            barrel(ctx, p, new FluidStack(Fluids.WATER, 150_000));
            ctx.level().destroyBlock(p, true);
            for (ItemEntity e : ctx.level().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(2))) {
                if (!e.getItem().is(FuelLogistics.FUEL_BARREL_ITEM.get())) continue;
                var f = e.getItem().getOrDefault(FuelLogistics.LIQUID.get(), SimpleFluidContent.EMPTY);
                if (f.is(Fluids.WATER)) dropped = f.getAmount();
                e.discard();
            }
        }

        public void measure(TestContext ctx) {
            ctx.check("fuel barrel: broken, it drops with its water", dropped == 150_000, dropped + " mB");
        }
    }

    /**
     * Saves from earlier builds. A stackable fuel tank of the first version (eln:fuel_tank, real mB: 64000) loads as a
     * barrel with the same 64 L. A barrel of the round-barrel build (1 mB counted as 1 L, no "units": 200) holds 200 L,
     * 200000 mB, now; a barrel saved now (units) keeps its mB; an old barrel item (eln:fluid, 150) places as 150 L.
     */
    static final class OldTankLoads implements TestCase {
        boolean alias;
        int first = -1, round = -1, now = -1, item = -1;

        public String id() {
            return "fuel_tank_loads_as_barrel";
        }

        public int ticks() {
            return 2;
        }

        static int load(TestContext ctx, BlockPos p, int amount, boolean units) {
            var be = barrel(ctx, p, FluidStack.EMPTY);
            var old = new net.neoforged.neoforge.fluids.capability.templates.FluidTank(Integer.MAX_VALUE);
            old.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.put("tank", old.writeToNBT(ctx.level().registryAccess(), new net.minecraft.nbt.CompoundTag()));
            if (units) tag.putInt("units", 1);
            be.loadWithComponents(tag, ctx.level().registryAccess());
            return be.tank.getFluidAmount();
        }

        public void build(TestContext ctx) {
            var old = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eln", "fuel_tank");
            alias = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(old) == FuelLogistics.FUEL_BARREL.get()
                && net.minecraft.core.registries.BuiltInRegistries.ITEM.get(old) == FuelLogistics.FUEL_BARREL_ITEM.get();
            first = load(ctx, ctx.at(1, 1, 1), 64000, false);
            round = load(ctx, ctx.at(2, 1, 1), 200, false);
            now = load(ctx, ctx.at(3, 1, 1), 200, true);
            var stack = FuelLogistics.FUEL_BARREL_ITEM.get().getDefaultInstance();
            stack.set(FuelLogistics.FLUID.get(), SimpleFluidContent.copyOf(new FluidStack(Fluids.WATER, 150)));
            item = mods.eln.oil.logistics.FluidStoreEntity.contents(stack, FuelBarrelEntity.OLD_LITRES).getAmount();
        }

        public void measure(TestContext ctx) {
            ctx.check("old fuel tank: its id is the barrel's", alias, "");
            ctx.check("old fuel tank: 64000 mB stay 64 L", first == 64000, first + " mB");
            ctx.check("round-barrel save: 200 L become 200000 mB", round == 200_000, round + " mB");
            ctx.check("current save: 200 mB stay 200 mB", now == 200, now + " mB");
            ctx.check("old barrel item: 150 L become 150000 mB", item == 150_000, item + " mB");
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
            barrel(ctx, ctx.at(1, 1, 1), new FluidStack(Oil.CRUDE.get(), 200));
            pipe(ctx, ctx.at(2, 1, 1), ctx.at(1, 1, 1));
            ctx.level().setBlock(ctx.at(3, 1, 1), FuelLogistics.FUEL_PIPE.get().defaultBlockState()
                .setValue(FuelPipeBlock.prop(Direction.fromDelta(-1, 0, 0)), FuelPipeBlock.Side.DISABLED), 3);
            b = barrel(ctx, ctx.at(4, 1, 1), FluidStack.EMPTY);
        }

        public void measure(TestContext ctx) {
            ctx.check("fuel pipe: nothing past a side turned off", b.tank.isEmpty(), b.tank.getFluidAmount() + " mB");
        }
    }

    static IFluidHandler cap(TestContext ctx, BlockPos p) {
        return ctx.level().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, p, Direction.NORTH);
    }

    /**
     * The storage tank, built facing east from (1, 1, 1): 12 blocks, 3 east, 2 south, 2 up; every block is the one 5000 L (5000000 mB)
     * tank; it takes no water once it holds crude.
     */
    static final class StorageTank implements TestCase {
        public String id() {
            return "storage_tank_built";
        }

        public int ticks() {
            return 5;
        }

        public void build(TestContext ctx) {
        }

        public void measure(TestContext ctx) {
            var block = FuelLogistics.STORAGE_TANK.get();
            BlockPos o = ctx.at(1, 1, 1);
            boolean built = block.build(ctx.level(), o, Direction.EAST);
            int n = 0;
            for (int x = 0; x < 3; x++)
                for (int z = 0; z < 2; z++)
                    for (int y = 0; y < 2; y++) if (ctx.level().getBlockState(o.offset(x, y, z)).is(block)) n++;
            ctx.check("storage tank: built, 3 x 2 x 2 blocks", built && n == 12, built + ", " + n + " blocks");
            var far = cap(ctx, o.offset(2, 1, 1));
            var near = cap(ctx, o);
            ctx.check("storage tank: every block is the one 5000 L tank", far != null && far == near && far.getTankCapacity(0) == 5_000_000,
                far == null ? "none" : far.getTankCapacity(0) + " mB");
            int in = far.fill(new FluidStack(Oil.CRUDE.get(), 6_000_000), IFluidHandler.FluidAction.EXECUTE);
            ctx.check("storage tank: 5000 L of crude go in", in == 5_000_000 && near.getFluidInTank(0).getAmount() == 5_000_000, in + " mB");
            ctx.check("storage tank: no water into crude", near.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 0, "");
            ctx.check("storage tank: no room for a second one in the same place", !block.build(ctx.level(), o.offset(1, 0, 0), Direction.EAST), "");
        }
    }

    /** A storage tank with 3000 L of water: breaking one of its blocks takes the whole tank, which drops with the water. */
    static final class StorageTankBreaks implements TestCase {
        int left = -1, dropped = -1;

        public String id() {
            return "storage_tank_breaks_whole";
        }

        public int ticks() {
            return 5;
        }

        public void build(TestContext ctx) {
            var block = FuelLogistics.STORAGE_TANK.get();
            BlockPos o = ctx.at(1, 1, 1);
            block.build(ctx.level(), o, Direction.EAST);
            cap(ctx, o).fill(new FluidStack(Fluids.WATER, 3_000_000), IFluidHandler.FluidAction.EXECUTE);
            ctx.level().destroyBlock(o.offset(2, 1, 1), true);
            left = 0;
            for (int x = 0; x < 3; x++)
                for (int z = 0; z < 2; z++)
                    for (int y = 0; y < 2; y++) if (ctx.level().getBlockState(o.offset(x, y, z)).is(block)) left++;
            for (ItemEntity e : ctx.level().getEntitiesOfClass(ItemEntity.class, new AABB(o).inflate(4))) {
                if (!e.getItem().is(FuelLogistics.STORAGE_TANK_ITEM.get())) continue;
                var f = e.getItem().getOrDefault(FuelLogistics.LIQUID.get(), SimpleFluidContent.EMPTY);
                dropped = dropped < 0 ? f.getAmount() : -2;   // (-2: dropped twice)
                e.discard();
            }
        }

        public void measure(TestContext ctx) {
            ctx.check("storage tank: one block broken takes the whole tank", left == 0, left + " blocks left");
            ctx.check("storage tank: it drops once, with its 3000 L", dropped == 3_000_000, dropped + " mB");
        }
    }
}
