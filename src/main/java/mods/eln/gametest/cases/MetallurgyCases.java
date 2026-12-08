package mods.eln.gametest.cases;

import mods.eln.Eln;
import mods.eln.gametest.TestCase;
import mods.eln.gametest.TestContext;
import mods.eln.metallurgy.Metallurgy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import java.util.List;

/** Metallurgy: coke, refractory bricks, the blast furnace and the arc furnace, and steel. */
public final class MetallurgyCases {
    private MetallurgyCases() {
    }

    public static void addTo(List<TestCase> cases) {
        cases.add(new Materials());
        cases.add(new CokeOvenBakes(false));
        cases.add(new CokeOvenBakes(true));
        cases.add(new BlastFurnaceSmelts());
        cases.add(new BlastFurnaceBlower());
        cases.add(new ArcFurnaceMelts(false));
        cases.add(new ArcFurnaceMelts(true));
    }

    /** A refractory brick box at x 1..3, z 2..4, y y0..y1 with the centre column (2, h0..h1, 3) hollow, leaving room
     *  for the controller at (1, ctrlY, 3) in the middle of the front wall (x = 1). */
    static void shell(TestContext ctx, int y0, int y1, int h0, int h1, int ctrlY) {
        var bricks = Metallurgy.REFRACTORY_BRICKS.get().defaultBlockState();
        for (int y = y0; y <= y1; y++)
            for (int x = 1; x <= 3; x++)
                for (int z = 2; z <= 4; z++) {
                    if (x == 1 && z == 3 && y == ctrlY) continue;
                    if (x == 2 && z == 3 && y >= h0 && y <= h1) continue;
                    ctx.level().setBlock(ctx.at(x, y, z), bricks, 3);
                }
    }

    /** A transparent node at (1, y, 3) of the shell's front wall, turned to face XN (out of the shell). */
    static mods.eln.node.transparent.TransparentNodeElement controller(TestContext ctx, int damage, int y) {
        var e = ctx.placeTransparent(damage, ctx.at(1, y, 3));
        e.front = mods.eln.misc.Direction.XN;
        e.reconnect();
        return e;
    }

    static ItemStack smelt(TestContext ctx, ItemStack in) {
        var level = ctx.level();
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(in), level)
            .map(r -> r.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    /**
     * Coke burns twice as long as coal; fire clay bakes into refractory brick; pig iron remelts into iron; the plate
     * machine presses steel ingots into steel plate.
     */
    static final class Materials implements TestCase {
        public String id() {
            return "metallurgy_materials";
        }

        public int ticks() {
            return 1;
        }

        public void build(TestContext ctx) {
        }

        public void measure(TestContext ctx) {
            int coke = new ItemStack(Metallurgy.COKE.get()).getBurnTime(RecipeType.SMELTING);
            int coal = new ItemStack(Items.COAL).getBurnTime(RecipeType.SMELTING);
            ctx.line("metallurgy: coke burns " + coke + " ticks, coal " + coal);
            ctx.check("metallurgy: coke burns twice as long as coal", coke == 2 * coal, coke + " vs " + coal);
            ItemStack brick = smelt(ctx, new ItemStack(Metallurgy.FIRE_CLAY.get()));
            ctx.check("metallurgy: fire clay smelts into refractory brick", brick.is(Metallurgy.REFRACTORY_BRICK.get()), brick.toString());
            ItemStack iron = smelt(ctx, new ItemStack(Metallurgy.PIG_IRON.get()));
            ctx.check("metallurgy: pig iron smelts into iron", iron.is(Items.IRON_INGOT), iron.toString());
            var r = Eln.plateMachineRecipes.getRecipe(new ItemStack(Metallurgy.STEEL_INGOT.get(), 64));
            ItemStack plate = r == null ? ItemStack.EMPTY : r.output[0];
            ctx.check("metallurgy: the plate machine presses steel plate", plate.is(Metallurgy.STEEL_PLATE.get()), plate.toString());
        }
    }

    /**
     * A coke oven in a whole 3x3x3 shell with 3 coal, nearly done with the first: one coke comes out, 2 coal are left.
     * With one shell brick missing nothing bakes, and the oven reports the one block.
     */
    static final class CokeOvenBakes implements TestCase {
        final boolean broken;
        mods.eln.metallurgy.CokeOvenElement oven;

        CokeOvenBakes(boolean broken) {
            this.broken = broken;
        }

        public String id() {
            return broken ? "coke_oven_needs_its_shell" : "coke_oven_bakes_coke";
        }

        public int width() {
            return 5;
        }

        public int depth() {
            return 6;
        }

        public int floorDepth() {
            return 6;
        }

        public int ticks() {
            return 120;
        }

        public void build(TestContext ctx) {
            shell(ctx, 1, 3, 2, 2, 2);
            if (broken) ctx.level().removeBlock(ctx.at(3, 3, 4), false);
            oven = (mods.eln.metallurgy.CokeOvenElement) controller(ctx, 0 + (85 << 6), 2);
            oven.inventory.setItem(mods.eln.metallurgy.CokeOvenElement.COAL_SLOT, new ItemStack(Items.COAL, 3));
            oven.progress = 0.9;
        }

        public void measure(TestContext ctx) {
            ItemStack coal = oven.inventory.getItem(mods.eln.metallurgy.CokeOvenElement.COAL_SLOT);
            ItemStack coke = oven.inventory.getItem(mods.eln.metallurgy.CokeOvenElement.COKE_SLOT);
            ctx.line("coke oven: " + oven.getWaila() + ", coal " + coal + ", coke " + coke);
            if (broken) {
                ctx.check("coke oven: a missing brick stops it", coke.isEmpty() && coal.getCount() == 3, coke + ", " + coal);
                ctx.check("coke oven: it reports the one wrong block", oven.faults == 1, "" + oven.faults);
            } else {
                ctx.check("coke oven: the shell is whole", oven.faults == 0, "" + oven.faults);
                ctx.check("coke oven: one coal baked into one coke", coke.is(Metallurgy.COKE.get()) && coke.getCount() == 1 && coal.getCount() == 2,
                    coke + ", " + coal);
            }
        }
    }

    /** Room for a shell at x 1..3, z 2..4 up to y 5, floor under all of it. */
    abstract static class ShellCase implements TestCase {
        public int width() {
            return 5;
        }

        public int depth() {
            return 6;
        }

        public int floorDepth() {
            return 6;
        }

        public int height() {
            return 7;
        }
    }

    static mods.eln.metallurgy.BlastFurnaceElement blastFurnace(TestContext ctx) {
        shell(ctx, 1, 4, 1, 4, 1);
        return (mods.eln.metallurgy.BlastFurnaceElement) controller(ctx, 4 + (85 << 6), 1);
    }

    /**
     * A blast furnace, its hearth at 1400 °C (a degree under SMELT_C + SMELT_SPAN), 3 iron ore, coke and one calcite,
     * the first ore nearly melted: one pig iron comes out, and the first flux makes one slag.
     */
    static final class BlastFurnaceSmelts extends ShellCase {
        mods.eln.metallurgy.BlastFurnaceElement bf;

        public String id() {
            return "blast_furnace_smelts_pig_iron";
        }

        public int ticks() {
            return 100;
        }

        public void build(TestContext ctx) {
            bf = blastFurnace(ctx);
            var inv = bf.inventory;
            inv.setItem(mods.eln.metallurgy.BlastFurnaceElement.ORE_SLOT, new ItemStack(Items.RAW_IRON, 3));
            inv.setItem(mods.eln.metallurgy.BlastFurnaceElement.COKE_SLOT, new ItemStack(Metallurgy.COKE.get(), 2));
            inv.setItem(mods.eln.metallurgy.BlastFurnaceElement.FLUX_SLOT, new ItemStack(Items.CALCITE, 1));
            bf.hearth.Tc = 1400 - (mods.eln.sim.PhysicalConstant.Tref - mods.eln.sim.PhysicalConstant.TCelsius);
            bf.progress = 0.9;
        }

        public void measure(TestContext ctx) {
            var inv = bf.inventory;
            ItemStack iron = inv.getItem(mods.eln.metallurgy.BlastFurnaceElement.IRON_SLOT), slag = inv.getItem(mods.eln.metallurgy.BlastFurnaceElement.SLAG_SLOT);
            ctx.line("blast furnace: " + bf.getWaila() + ", pig iron " + iron + ", slag " + slag);
            ctx.check("blast furnace: the shell is whole", bf.faults == 0, "" + bf.faults);
            ctx.check("blast furnace: one ore melted into pig iron", iron.is(Metallurgy.PIG_IRON.get()) && iron.getCount() == 1
                && inv.getItem(mods.eln.metallurgy.BlastFurnaceElement.ORE_SLOT).getCount() == 2, iron.toString());
            ctx.check("blast furnace: the calcite went into one slag", slag.is(Metallurgy.SLAG.get()) && slag.getCount() == 1
                && inv.getItem(mods.eln.metallurgy.BlastFurnaceElement.FLUX_SLOT).isEmpty(), slag.toString());
        }
    }

    /**
     * A cold blast furnace with coke, its blower fed 50 V through a low voltage cable on its front: the blower runs near
     * full blast and the hearth heats (a coke taken, the hearth well above the air after 20 s).
     */
    static final class BlastFurnaceBlower extends ShellCase {
        mods.eln.metallurgy.BlastFurnaceElement bf;

        public String id() {
            return "blast_furnace_blower_heats_hearth";
        }

        public int ticks() {
            return 400;
        }

        public void build(TestContext ctx) {
            bf = blastFurnace(ctx);
            bf.inventory.setItem(mods.eln.metallurgy.BlastFurnaceElement.COKE_SLOT, new ItemStack(Metallurgy.COKE.get(), 2));
            ctx.placeSix(Wp10aCases.LV_CABLE, ctx.at(0, 1, 3));
            var src = (mods.eln.sixnode.electricalsource.ElectricalSourceElement) ctx.placeSix(Wp10aCases.SOURCE, ctx.at(0, 1, 4));
            src.networkUnserialize(ctx.stream(out -> {
                out.writeByte(mods.eln.sixnode.electricalsource.ElectricalSourceElement.setVoltageId);
                out.writeFloat(50f);
            }));
        }

        public void measure(TestContext ctx) {
            double c = bf.hearth.Tc;
            ctx.line("blast furnace: " + bf.getWaila() + ", blower " + bf.blast());
            ctx.check("blast furnace: the blower runs near full blast on 50 V", bf.blast() > 0.85 && bf.blast() < 1.05, "" + bf.blast());
            ctx.check("blast furnace: a coke went into the fire", bf.inventory.getItem(mods.eln.metallurgy.BlastFurnaceElement.COKE_SLOT).getCount() == 1, "");
            ctx.check("blast furnace: the hearth heats (over 200 degrees in 20 s)", c > 200, String.format("%.0f", c));
        }
    }

    /**
     * An arc furnace on 800 V (a high voltage cable on its left flank), 2 pig iron and an electrode, the first nearly
     * melted: one steel ingot, the electrode worn by one, the arc at its 5 kW. With the electrode on its last use it is
     * used up, and with no electrode the arc goes out.
     */
    static final class ArcFurnaceMelts implements TestCase {
        static final int HV_CABLE = 12 + (32 << 6);   // High Voltage Cable
        final boolean lastUse;
        mods.eln.metallurgy.ArcFurnaceElement af;
        double struckP;
        mods.eln.sim.IProcess meter;

        ArcFurnaceMelts(boolean lastUse) {
            this.lastUse = lastUse;
        }

        public String id() {
            return lastUse ? "arc_furnace_uses_up_electrode" : "arc_furnace_makes_steel";
        }

        public int ticks() {
            return 100;
        }

        public void build(TestContext ctx) {
            var p = ctx.at(3, 1, 1);
            af = (mods.eln.metallurgy.ArcFurnaceElement) ctx.placeTransparent(8 + (85 << 6), p);
            af.front = mods.eln.misc.Direction.XN;
            af.reconnect();
            var cp = Wp10aCases.off(p, af.front.left());
            ctx.placeSix(HV_CABLE, cp);
            var src = (mods.eln.sixnode.electricalsource.ElectricalSourceElement) ctx.placeSix(Wp10aCases.SOURCE, Wp10aCases.off(cp, mods.eln.misc.Direction.XP));
            src.networkUnserialize(ctx.stream(out -> {
                out.writeByte(mods.eln.sixnode.electricalsource.ElectricalSourceElement.setVoltageId);
                out.writeFloat(800f);
            }));
            af.inventory.setItem(mods.eln.metallurgy.ArcFurnaceElement.IRON_SLOT, new ItemStack(Metallurgy.PIG_IRON.get(), 2));
            ItemStack e = new ItemStack(Metallurgy.GRAPHITE_ELECTRODE.get());
            if (lastUse) e.setDamageValue(e.getMaxDamage() - 1);
            af.inventory.setItem(mods.eln.metallurgy.ArcFurnaceElement.ELECTRODE_SLOT, e);
            af.progress = 0.9;
            mods.eln.Eln.simulator.addSlowProcess(meter = t -> struckP = Math.max(struckP, af.arc.getP()));
        }

        public void measure(TestContext ctx) {
            mods.eln.Eln.simulator.removeSlowProcess(meter);
            ItemStack steel = af.inventory.getItem(mods.eln.metallurgy.ArcFurnaceElement.STEEL_SLOT);
            ItemStack e = af.inventory.getItem(mods.eln.metallurgy.ArcFurnaceElement.ELECTRODE_SLOT);
            ctx.line("arc furnace: " + af.getWaila() + ", steel " + steel + ", electrode " + e + ", peak " + struckP + " W");
            ctx.check("arc furnace: one pig iron made one steel ingot", steel.is(Metallurgy.STEEL_INGOT.get()) && steel.getCount() >= 1, steel.toString());
            ctx.check("arc furnace: the arc ran near 5 kW", struckP > 4000 && struckP < 5200, String.format("%.0f W", struckP));
            // (at 5 kW on a medium voltage cable it burnt the cable within half a minute)
            ctx.check("arc furnace: within its cable's nominal power", af.desc.nominalP <= af.desc.cable.electricalNominalPower,
                af.desc.nominalP + " W on a " + af.desc.cable.electricalNominalPower + " W cable");
            if (lastUse) {
                ctx.check("arc furnace: the worn-out electrode is gone", e.isEmpty(), e.toString());
                ctx.check("arc furnace: no electrode, no arc", af.arc.getP() < 1 && steel.getCount() == 1, String.format("%.1f W", af.arc.getP()));
            } else ctx.check("arc furnace: the electrode wore by one use", e.getDamageValue() >= 1, "" + e.getDamageValue());
        }
    }
}
