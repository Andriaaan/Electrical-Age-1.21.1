package mods.eln.datagen;

import mods.eln.Eln;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

/**
 * NeoForge datagen (P5): `gradlew runData` writes src/generated/resources (committed, a resources dir).
 * Datagen owns lang, item tags, item models and block states, recipes and their advancements; script/gen_ore_data.py
 * owns the ore loot tables, worldgen and the mineable block tag (one owner per file).
 */
public final class ElnDataGen {
    private ElnDataGen() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(GatherDataEvent.class, ElnDataGen::gather);
    }

    static void gather(GatherDataEvent event) {
        var gen = event.getGenerator();
        PackOutput out = gen.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();
        ExistingFileHelper files = event.getExistingFileHelper();
        gen.addProvider(event.includeClient(), new ElnLang(out));
        gen.addProvider(event.includeClient(), new ElnModels(out));
        // (EA writes no block tags here; the item tags provider needs their lookup)
        var blockTags = gen.addProvider(event.includeServer(), new BlockTagsProvider(out, lookup, Eln.MODID, files) {
            @Override
            protected void addTags(HolderLookup.Provider registries) {
            }
        });
        gen.addProvider(event.includeServer(), new ElnItemTags(out, lookup, blockTags.contentsGetter(), files));
        gen.addProvider(event.includeServer(), new ElnRecipeProvider(out, lookup));
    }
}
