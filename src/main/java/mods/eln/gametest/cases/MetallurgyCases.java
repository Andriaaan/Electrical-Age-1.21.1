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
}
