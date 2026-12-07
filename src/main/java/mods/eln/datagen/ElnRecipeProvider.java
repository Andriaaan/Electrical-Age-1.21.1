package mods.eln.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;

import java.util.concurrent.CompletableFuture;

/** Datagen: the EA crafting and smelting recipes (ElnRecipes) as recipe + advancement JSON. */
public class ElnRecipeProvider extends RecipeProvider {
    public ElnRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // the provider may run more than once: start from scratch
        ElnRecipesBase.problems.clear();
        ElnRecipesBase.fixes.clear();
        ElnRecipesBase.skipped.clear();
        ElnRecipesBase.nameUse.clear();
        ElnRecipesBase.smelted.clear();
        ElnRecipesBase.craftingAttempted = ElnRecipesBase.craftingRegistered = ElnRecipesBase.smeltingAdded = 0;
        ElnRecipesBase.out = output;
        ElnRecipesBase.hasItem = i -> has(i);
        ElnRecipesBase.hasTag = t -> has(t);
        ElnRecipes.registerAll();
        mods.eln.Eln.LOG.info("Electrical Age recipes: crafting {}/{}, smelting {}; 1.7.10 pattern fixes {}; skipped {}",
            ElnRecipesBase.craftingRegistered, ElnRecipesBase.craftingAttempted, ElnRecipesBase.smeltingAdded,
            ElnRecipesBase.fixes.size(), ElnRecipesBase.skipped);
        for (String f : ElnRecipesBase.fixes) mods.eln.Eln.LOG.info("recipe fix: {}", f);
        if (!ElnRecipesBase.problems.isEmpty())
            throw new IllegalStateException("Electrical Age: " + ElnRecipesBase.problems.size() + " recipe problem(s):\n  "
                + String.join("\n  ", ElnRecipesBase.problems));
    }
}
