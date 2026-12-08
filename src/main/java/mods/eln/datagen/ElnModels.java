package mods.eln.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import mods.eln.Eln;
import mods.eln.generic.GenericItemBlockUsingDamageDescriptor;
import mods.eln.generic.GenericItemUsingDamageDescriptor;
import mods.eln.generic.IDescriptorItem;
import mods.eln.registry.ElnRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Item models, block states and block models (P3 R1; 1.21.1 formats). Items get the flat icon 1.12 showed
 * (the descriptor's 1.7.10 icon name, in textures/items or textures/blocks; both directories are stitched into the item
 * and block atlases by assets/minecraft/atlases/*.json, which extend the vanilla atlases). Node, ghost and light blocks are drawn by block-entity renderers or not at all:
 * a particle-only model. Ores are cubes; energy converters are the 1.12 cube (front fixed for now).
 */
public class ElnModels implements DataProvider {
    static final Set<String> HANDHELD = Set.of();

    final PackOutput output;
    final List<String> missing = new ArrayList<>();

    public ElnModels(PackOutput output) {
        this.output = output;
    }

    static boolean textureExists(String tex) {
        return Eln.class.getClassLoader().getResource("assets/eln/textures/" + tex + ".png") != null;
    }

    /** "items/x" or "blocks/x" for an icon name (with or without "eln:"), items first; null if neither exists. */
    static String iconTexture(String icon, boolean blockFirst) {
        if (icon == null) return null;
        String n = icon.startsWith("eln:") ? icon.substring(4) : icon;
        String[] order = blockFirst ? new String[]{"blocks/", "items/"} : new String[]{"items/", "blocks/"};
        for (String dir : order) if (textureExists(dir + n)) return dir + n;
        return null;
    }

    String itemTexture(String name, Item item) {
        // the redrawn icon set: textures/item/<registry id>.png (the schematic set overrides the same paths in a pack)
        if (textureExists("item/" + name)) return "item/" + name;
        // 26.x oil machines: the macerator's icons until their own exist
        if (name.endsWith("tar_sand_separator")) return itemTexture(name.replace("tar_sand_separator", "macerator"), item);
        if (name.endsWith("oil_pump")) return itemTexture(name.replace("oil_pump", "compressor"), item);
        if (name.endsWith("electric_heater")) return itemTexture("large_rheostat", item);
        if (name.equals("boiler")) return itemTexture("electrical_furnace", item);
        if (name.startsWith("fractionating_column")) return itemTexture("fuel_heat_furnace", item);
        if (name.equals("flare_stack")) return itemTexture("fuel_heat_furnace", item);
        if (name.endsWith("v_steam_turbine")) return itemTexture(name.replace("_steam_turbine", "_turbine"), item);
        if (item instanceof IDescriptorItem di) {
            Object d = di.getEaDescriptor();
            if (d instanceof GenericItemUsingDamageDescriptor g) return iconTexture(g.getIconName(), false);
            if (d instanceof GenericItemBlockUsingDamageDescriptor b) return iconTexture(b.getIconName(), true);
        }
        String t = iconTexture(name, false);
        if (t == null) t = iconTexture(name.replace("e_coal_", "ecoal_"), false);
        if (t == null && name.equals("item_creative_tab")) t = iconTexture("elncreativetab", false);
        return t;
    }

    static JsonObject obj(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof String s) o.addProperty((String) kv[i], s);
            else o.add((String) kv[i], (com.google.gson.JsonElement) v);
        }
        return o;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(Eln.MODID);
        List<CompletableFuture<?>> out = new ArrayList<>();
        // blocks
        out.add(DataProvider.saveStable(cache, obj("textures", obj("particle", "minecraft:block/iron_block")),
            assets.resolve("models/block/particle_iron.json")));
        out.add(DataProvider.saveStable(cache, obj("textures", obj("particle", "minecraft:block/glass")),
            assets.resolve("models/block/particle_none.json")));
        out.add(DataProvider.saveStable(cache, obj("loader", "eln:voxel_node", "textures", obj("particle", "eln:block/pipe_iron")),
            assets.resolve("models/block/voxel_node.json")));
        for (Block b : BuiltInRegistries.BLOCK) {
            var id = BuiltInRegistries.BLOCK.getKey(b);
            if (!id.getNamespace().equals(Eln.MODID)) continue;
            String name = id.getPath();
            String model;
            if (b instanceof mods.eln.ore.OreBlock ore) {
                String tex = iconTexture(ore.descriptor.getIconName(), true);
                if (tex == null) missing.add("block " + name);
                model = "eln:block/" + name;
                out.add(DataProvider.saveStable(cache, obj("parent", "minecraft:block/cube_all", "textures",
                    obj("all", "eln:" + (tex == null ? "blocks/ore" : tex))), assets.resolve("models/block/" + name + ".json")));
            } else if (b instanceof mods.eln.transparentnode.energyconverter.EnergyConverterElnToOtherBlock) {
                // the synchronous-condenser models (AdventurAgent, tools/models/converter.py; OBJ in src/main/resources),
                // turned so their EA face is the node's FRONT
                JsonObject variants = new JsonObject();
                for (int f = 0; f <= 6; f++) {
                    JsonObject v = obj("model", converterModel(name));
                    int[] r = CONVERTER_ROT[f];
                    if (r[0] != 0) v.addProperty("x", r[0]);
                    if (r[1] != 0) v.addProperty("y", r[1]);
                    variants.add("front=" + f, v);
                }
                out.add(DataProvider.saveStable(cache, obj("variants", variants), assets.resolve("blockstates/" + name + ".json")));
                continue;
            } else if (id.getPath().equals("crude_oil") || id.getPath().equals("reservoir_oil") || id.getPath().equals("tar_sand") || id.getPath().equals("well_casing")
                || id.getPath().equals("fuel_pipe") || id.getPath().equals("fuel_barrel") || id.getPath().equals("storage_tank")) {
                continue;   // oil: hand-written in src/main/resources (fluids, fuel pipe, barrel and tank)
            } else if (b instanceof mods.eln.node.voxel.VoxelNodeBlock) {
                // baked from its parts (client/render/VoxelModel: the eln:voxel_node geometry loader)
                out.add(DataProvider.saveStable(cache, obj("variants", obj("", obj("model", "eln:block/voxel_node"))), assets.resolve("blockstates/" + name + ".json")));
                continue;
            } else if (b instanceof mods.eln.sixnode.lampsocket.LightBlock) {
                model = "eln:block/particle_none";
            } else {
                model = "eln:block/particle_iron";
            }
            JsonArray parts = new JsonArray();
            parts.add(obj("apply", obj("model", model)));
            out.add(DataProvider.saveStable(cache, obj("multipart", parts), assets.resolve("blockstates/" + name + ".json")));
        }
        // items (1.21.1 item models; no item definitions)
        Path itemModels = assets.resolve("models/item");
        for (var h : ElnRegistry.ALL_ITEMS) {
            Item item = h.get();
            String name = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (item instanceof mods.eln.node.transparent.TransparentNodeItem ti && ti.descriptor instanceof mods.eln.transparentnode.energyconverter.EnergyConverterElnToOtherDescriptor) {
                out.add(DataProvider.saveStable(cache, obj("parent", converterModel(name)), itemModels.resolve(name + ".json")));
                continue;
            }
            if (name.equals("replicator_spawn_egg")) {
                out.add(DataProvider.saveStable(cache, obj("parent", "minecraft:item/generated", "textures",
                    obj("layer0", "minecraft:item/egg")), itemModels.resolve(name + ".json")));
                continue;
            }
            if (item instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof mods.eln.ore.OreBlock) {
                out.add(DataProvider.saveStable(cache, obj("parent", "eln:block/" + name), itemModels.resolve(name + ".json")));
                continue;
            }
            String tex = itemTexture(name, item);
            if (tex == null) {
                missing.add("item " + name);
                tex = "items/missing";
            }
            // the data-log print had an empty icon (1.12 drew the graph over it): vanilla paper in the GUI
            String layer = name.equals("data_logger_print") ? "minecraft:item/paper" : "eln:" + tex;
            JsonObject flat = obj("parent", HANDHELD.contains(name) ? "minecraft:item/handheld" : "minecraft:item/generated",
                "textures", obj("layer0", layer));
            Object d = item instanceof mods.eln.generic.IDescriptorItem di ? di.getEaDescriptor() : null;
            String base = null;   // the 3D view's model (builtin/entity: ElnItemRenderer draws the device)
            if (d instanceof mods.eln.generic.GenericItemBlockUsingDamageDescriptor gd && gd.hasItemDraw()) {
                // R5: the pose per context is the base model's display block (device_six / device_transparent)
                String parent = d instanceof mods.eln.node.six.SixNodeDescriptor ? "eln:item/device_six" : "eln:item/device_transparent";
                base = "eln:item/" + name + "_3d";
                out.add(DataProvider.saveStable(cache, obj("parent", parent, "textures", obj("particle", "eln:" + tex)),
                    itemModels.resolve(name + "_3d.json")));
            } else if (d instanceof mods.eln.generic.GenericItemUsingDamageDescriptor gi && gi.hasItemDraw()) {
                // R5: item descriptors with a live look: model items (X-ray scanner) in their own pose, the data-log
                // print in the flat item's
                base = "eln:item/" + name + "_3d";
                out.add(DataProvider.saveStable(cache, gi.itemDrawParent() != null
                        ? obj("parent", gi.itemDrawParent(), "textures", obj("particle", "eln:" + tex))
                        : obj("parent", "minecraft:builtin/entity", "display", generatedDisplay()),
                    itemModels.resolve(name + "_3d.json")));
            }
            if (base != null) {
                // the flat icon in the GUI, the device's 3D draw everywhere else
                out.add(DataProvider.saveStable(cache, flat, itemModels.resolve(name + "_icon.json")));
                out.add(DataProvider.saveStable(cache, obj("loader", "neoforge:separate_transforms", "base", obj("parent", base),
                    "perspectives", obj("gui", obj("parent", "eln:item/" + name + "_icon"))), itemModels.resolve(name + ".json")));
                continue;
            }
            if (d instanceof mods.eln.item.electricalitem.ElectricalLampItem lamp) {
                // R5: flashlights show their "on" icon while lit (item property eln:lit, client/render/LitProperty)
                String onTex = textureExists("item/" + name + "_on") ? "item/" + name + "_on"
                    : iconTexture(lamp.getIconName().replaceAll("off$", "on"), false);
                if (onTex != null) {
                    out.add(DataProvider.saveStable(cache, obj("parent", "minecraft:item/generated", "textures", obj("layer0", "eln:" + onTex)),
                        itemModels.resolve(name + "_on.json")));
                    JsonArray overrides = new JsonArray();
                    overrides.add(obj("predicate", obj("eln:lit", new com.google.gson.JsonPrimitive(1)), "model", "eln:item/" + name + "_on"));
                    flat.add("overrides", overrides);
                } else missing.add("lit icon " + name);
            }
            out.add(DataProvider.saveStable(cache, flat, itemModels.resolve(name + ".json")));
        }
        if (!missing.isEmpty()) Eln.LOG.warn("ElnModels: no texture for {} entries: {}", missing.size(), missing);
        return CompletableFuture.allOf(out.toArray(CompletableFuture[]::new));
    }

    /** minecraft:item/generated's poses (1.21.1), for a builtin/entity base drawn like a flat item. */
    static JsonObject generatedDisplay() {
        com.google.gson.Gson g = new com.google.gson.Gson();
        return g.fromJson("{\"ground\":{\"rotation\":[0,0,0],\"translation\":[0,2,0],\"scale\":[0.5,0.5,0.5]},"
            + "\"head\":{\"rotation\":[0,180,0],\"translation\":[0,13,7],\"scale\":[1,1,1]},"
            + "\"thirdperson_righthand\":{\"rotation\":[0,0,0],\"translation\":[0,3,1],\"scale\":[0.55,0.55,0.55]},"
            + "\"firstperson_righthand\":{\"rotation\":[0,-90,25],\"translation\":[1.13,3.2,1.13],\"scale\":[0.68,0.68,0.68]},"
            + "\"fixed\":{\"rotation\":[0,180,0],\"scale\":[1,1,1]}}", JsonObject.class);
    }

    @Override
    public String getName() {
        return "EA models";
    }

    /** FRONT (vanilla direction index, 6 = unknown) -> {x, y} rotation of the north-facing converter model. */
    static final int[][] CONVERTER_ROT = {{90, 0}, {270, 0}, {0, 0}, {0, 180}, {0, 270}, {0, 90}, {0, 0}};

    /** eln:energy_converter_eln_to_other_lvublock -> eln:block/energy_converter_lvu. */
    static String converterModel(String name) {
        return "eln:block/energy_converter_" + name.replace("energy_converter_eln_to_other_", "").replace("block", "");
    }
}
