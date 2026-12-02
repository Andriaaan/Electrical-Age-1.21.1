#!/usr/bin/env python3
"""Convert the 26.x resource formats in src/main/resources and src/generated/resources to Minecraft 1.21.1.

Idempotent; run from the repository root after regenerating resources with the 26.x datagen.
- Recipes: ingredients written as strings ("minecraft:iron_ingot", "#c:ingots/iron") become objects
  ({"item": ...} / {"tag": ...}).
- Recipe advancements: recipe_unlocked's "recipes" becomes "recipe".
- Item model definitions (assets/eln/items/*.json, 26.x) become 1.21.1 item models (assets/eln/models/item):
  3D devices (minecraft:select on display_context with the eln:device special renderer) become a
  neoforge:separate_transforms model: the flat icon in the GUI, the 3D base (builtin/entity, drawn by
  ElnItemRenderer) elsewhere; the flashlights' eln:lit condition becomes an item property override.
- The 3D device poses (models/item/device_*.json) get the builtin/entity parent.
- Buckets (neoforge:fluid_container) become the 1.21.1 fluid container model.
- Lang: the key category name.
"""
import json
import os
import shutil
import sys

ROOTS = ["src/main/resources", "src/generated/resources"]

# minecraft:item/generated's poses (1.21.1)
GENERATED_DISPLAY = {
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]},
}


def load(p):
    with open(p, encoding="utf-8") as f:
        return json.load(f)


def save(p, j):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(j, f, indent=2)
        f.write("\n")


def ingredient(v):
    if isinstance(v, str):
        return {"tag": v[1:]} if v.startswith("#") else {"item": v}
    if isinstance(v, list):
        return [ingredient(x) for x in v]
    return v


def convert_recipe(j):
    if "key" in j and isinstance(j["key"], dict):
        j["key"] = {k: ingredient(v) for k, v in j["key"].items()}
    if "ingredients" in j and isinstance(j["ingredients"], list):
        j["ingredients"] = [ingredient(v) for v in j["ingredients"]]
    if "ingredient" in j:
        j["ingredient"] = ingredient(j["ingredient"])
    return j


def model_path(root, model_id):
    ns, path = model_id.split(":", 1) if ":" in model_id else ("minecraft", model_id)
    return os.path.join(root, "assets", ns, "models", path + ".json")


def find_model(model_id):
    return find_model_in(model_id)[1]


def find_model_in(model_id):
    """(resources root, path) of an existing model file, or (None, None)."""
    for r in ROOTS:
        p = model_path(r, model_id)
        if os.path.exists(p):
            return r, p
    return None, None


def convert_item(root, name, j):
    m = j["model"]
    out = model_path(root, "eln:item/" + name)
    t = m["type"]
    if t == "minecraft:model":
        if m["model"] != "eln:item/" + name:
            save(out, {"parent": m["model"]})
        elif not find_model(m["model"]):
            print("warning: no model for item", name, file=sys.stderr)
    elif t == "minecraft:select":
        gui = next(c["model"]["model"] for c in m["cases"] if c["when"] == "gui")
        base = m["fallback"]["base"]
        if base == gui:
            # the flat model is also the 3D view's base (the data logger print): a builtin/entity base of its own,
            # with the flat item's poses (minecraft:item/generated)
            base = "eln:item/" + name + "_3d"
            save(model_path(root, base), {"parent": "minecraft:builtin/entity", "display": GENERATED_DISPLAY})
        if gui == "eln:item/" + name:
            src_root, src = find_model_in(gui)
            if src and load(src).get("loader") != "neoforge:separate_transforms":
                shutil.move(src, model_path(src_root, "eln:item/" + name + "_icon"))
            gui = "eln:item/" + name + "_icon"
        save(out, {"loader": "neoforge:separate_transforms", "base": {"parent": base},
                   "perspectives": {"gui": {"parent": gui}}})
    elif t == "minecraft:condition" and m.get("property") == "eln:lit":
        off, on = m["on_false"]["model"], m["on_true"]["model"]
        target = find_model(off) if off == "eln:item/" + name else None
        mj = load(target) if target else {"parent": off}
        mj["overrides"] = [{"predicate": {"eln:lit": 1}, "model": on}]
        save(target or out, mj)
    elif t == "neoforge:fluid_container":
        save(out, {"parent": "neoforge:item/bucket", "loader": "neoforge:fluid_container", "fluid": m["fluid"],
                   "textures": m.get("textures", {})})
    else:
        print("warning: item", name, "has an unknown model type", t, file=sys.stderr)


def main():
    n_rec = n_items = 0
    for r in ROOTS:
        for d in ["data/eln/recipe"]:
            base = os.path.join(r, d)
            if not os.path.isdir(base):
                continue
            for f in sorted(os.listdir(base)):
                p = os.path.join(base, f)
                j = load(p)
                c = convert_recipe(json.loads(json.dumps(j)))
                if c != j:
                    save(p, c)
                    n_rec += 1
    # recipe advancements: the recipe_unlocked trigger names its recipe under "recipe" on 1.21.1
    for r in ROOTS:
        for dirpath, _, files in os.walk(os.path.join(r, "data/eln/advancement")):
            for f in files:
                p = os.path.join(dirpath, f)
                j = load(p)
                changed = False
                for c in j.get("criteria", {}).values():
                    cond = c.get("conditions", {})
                    if c.get("trigger") == "minecraft:recipe_unlocked" and "recipes" in cond:
                        cond["recipe"] = cond.pop("recipes")
                        changed = True
                if changed:
                    save(p, j)
    for r in ROOTS:
        base = os.path.join(r, "assets/eln/items")
        if not os.path.isdir(base):
            continue
        for f in sorted(os.listdir(base)):
            convert_item(r, f[:-5], load(os.path.join(base, f)))
            n_items += 1
        shutil.rmtree(base)
    for d in ["device_six", "device_transparent", "device_obj"]:
        p = find_model("eln:item/" + d)
        if p:
            j = load(p)
            if j.get("parent") != "minecraft:builtin/entity":
                j = {"parent": "minecraft:builtin/entity", **{k: v for k, v in j.items() if k != "parent"}}
                save(p, j)
    # the voxel node: a 26.x custom blockstate model type -> a block model with EA's geometry loader (VoxelModel)
    for name in ["voxel_node", "voxel_node_fence", "voxel_node_wooden_fence", "voxel_node_wall"]:
        p = "src/generated/resources/assets/eln/blockstates/" + name + ".json"
        if os.path.exists(p) and load(p).get("variants", {}).get("", {}).get("type") == "eln:voxel_node":
            save(p, {"variants": {"": {"model": "eln:block/voxel_node"}}})
    save("src/generated/resources/assets/eln/models/block/voxel_node.json",
         {"loader": "eln:voxel_node", "textures": {"particle": "eln:block/pipe_iron"}})
    lang = "src/generated/resources/assets/eln/lang/en_us.json"
    if os.path.exists(lang):
        j = load(lang)
        if "key.categories.eln" not in j:
            j["key.categories.eln"] = "Electrical Age"
            save(lang, dict(sorted(j.items())))
    print("recipes converted:", n_rec, "item definitions converted:", n_items)


if __name__ == "__main__":
    main()
