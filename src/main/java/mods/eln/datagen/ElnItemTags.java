package mods.eln.datagen;

import mods.eln.Eln;
import mods.eln.misc.OreDictTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Item tags: EA's items in the tags of their 1.12 ore dictionary names (OreDictTags.EA_ENTRIES, recorded by the
 * addToOre calls of Wp12a/Wp12c), and each c:group/x tag in its c:group parent (convention tags).
 */
public class ElnItemTags extends ItemTagsProvider {
    public ElnItemTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                       CompletableFuture<TagsProvider.TagLookup<Block>> blockTags, ExistingFileHelper files) {
        super(output, lookup, blockTags, Eln.MODID, files);
    }

    static Item itemOf(Object descriptor) {
        if (descriptor instanceof mods.eln.generic.GenericItemUsingDamageDescriptor d) return d.parentItem;
        if (descriptor instanceof mods.eln.generic.GenericItemBlockUsingDamageDescriptor d) return d.parentItem;
        throw new IllegalStateException("ElnItemTags: no item for " + descriptor);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        for (Map.Entry<String, List<Object>> e : OreDictTags.EA_ENTRIES.entrySet()) {
            TagKey<Item> tag = OreDictTags.tag(e.getKey());
            var appender = tag(tag);
            for (Object d : e.getValue()) {
                Item item = itemOf(d);
                appender.add(ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(item)));
            }
            ResourceLocation id = tag.location();
            int slash = id.getPath().indexOf('/');
            if (id.getNamespace().equals("c") && slash > 0) {
                TagKey<Item> parent = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", id.getPath().substring(0, slash)));
                tag(parent).addTag(tag);
            }
        }
        // metallurgy: plain items, not EA descriptors
        metal("ingots", "steel", mods.eln.metallurgy.Metallurgy.STEEL_INGOT.get());
        metal("plates", "steel", mods.eln.metallurgy.Metallurgy.STEEL_PLATE.get());
        tag(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "coal_coke")))
            .add(ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(mods.eln.metallurgy.Metallurgy.COKE.get())));
    }

    /** Puts {@code item} into c:{@code kind}/{@code material} and that tag into c:{@code kind}. */
    private void metal(String kind, String material, Item item) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", kind + "/" + material));
        tag(tag).add(ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(item)));
        tag(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", kind))).addTag(tag);
    }
}
