# Minecraft 1.21.1 port (NeoForge 21.1)

The `main` branch of this repository takes the 26.3 port (upstream branch `ports/26.3`, see the rest of `docs/`) back to
Minecraft 1.21.1 on NeoForge 21.1 with Java 21. The simulator, devices, GUIs and content are the 26.3 port's; what
changed is the layer between them and the game.

## Build, test, run

| Task | Command |
|---|---|
| Build the jar (`build/libs/eln-1.21.1-0.1.0-port.jar`) | `./gradlew build` |
| Unit and property tests (146) | `./gradlew test` |
| All GameTests on a headless server: the 26.x suite (devices, golden 1.12 comparisons, save/load of every node) and the 1.21.1 smoke tests (216) | `./gradlew runGameTestServer` |
| Render check: device gallery screenshots in a flat world (`runs/visualCheck/screenshots`) | `./gradlew runVisualCheck` |
| Datagen: lang, item tags, item models and block states, recipes into `src/generated/resources` (committed) | `./gradlew runData` |
| Dev client / server | `./gradlew runClient` / `./gradlew runServer` |

Only JDK 21 is needed. Kotlin and commons-math are bundled in the jar (jarJar); dev runs get them through
`additionalRuntimeClasspath`.

## What differs from the 26.3 port

| Area | 1.21.1 | Where |
|---|---|---|
| NBT getters | 26.x `CompoundTag.getIntOr(key, fallback)`... are static helpers in Java and extension functions in Kotlin (same names and semantics) | `compat/Nbt.java`, `compat/NbtExt.kt` |
| Transfer API | The subset of the later NeoForge transfer API the devices use (transactions, `ResourceHandler`, `EnergyHandler`, fluid/item resources) is reimplemented in `mods.eln.transfer`; `Caps` bridges it to the 1.21.1 `IFluidHandler`, `IItemHandler` and `IEnergyStorage` capabilities both ways. Other mods' handlers can't roll back: a transfer into one is simulated when made and executed at the outermost commit | `transfer/` |
| Rendering | The GL11 recorder (`gl/`) is unchanged. Its batches go to RenderTypes built from render-state shards (vanilla entity shaders; blend modes as before) and are written to the frame's `MultiBufferSource`. Unlit batches get an upward normal instead of a shader define | `client/render/ElnPipelines.java`, `GlSubmit.java` |
| Block entity renderers | `render(...)` instead of extract/submit | `node/six/SixNodeRender.java`, `node/transparent/TransparentNodeRender.java` |
| Device items | `neoforge:separate_transforms` item models: the flat icon in the GUI, a `builtin/entity` base elsewhere, drawn by a `BlockEntityWithoutLevelRenderer` (context "entity" for ground/fixed/head, else "hand") | `client/render/ElnItemRenderer.java`, `models/item/device_*.json` |
| Voxel cables | A geometry loader (`eln:voxel_node`) baking to a dynamic model, quads cached per block while the mesher asks face by face | `client/render/VoxelModel.java` |
| Flashlight icon | Item property `eln:lit` with a model override | `client/render/LitProperty.java` |
| Outlines | `RenderHighlightEvent.Block` | `client/render/KitOutline.java`, `ChiselOutline.java` |
| Fluids | `IClientFluidTypeExtensions` | `client/ElnClient.java` |
| Registration | `ElnBlocks` / `ElnItems` accept the later `registerBlock(name, factory, properties -> ...)` form | `registry/ElnBlocks.java`, `ElnItems.java` |
| E-Coal armour | An `ArmorMaterial` registry entry, `ElectricalArmor extends ArmorItem`; texture `textures/models/armor/ecoal_layer_*.png` | `registry/batch/Wp12dContent.java` |
| Config | `ModConfig.Type.SERVER` (synced to clients), file `eln-synced.toml` | `Eln.java` |
| Kit recipes | 1.21.1 `CustomRecipe` (recipe book: `getIngredients`/`getResultItem`) | `node/voxel/CableKitRecipes.java`, `PipeKitRecipes.java` |
| Data | `src/generated/resources` comes from datagen (`./gradlew runData`, `datagen/`) in the 1.21.1 formats: 1.21.1 recipe builders, item models instead of item definitions (separate_transforms for 3D devices, an `eln:lit` override for flashlights), the voxel blockstate on its geometry loader. Rerun it after changing items, recipes or lang and commit the output. Hand-written data in `src/main/resources` was converted once: ore features (`worldgen/configured_feature`), ore loot tables, the block atlas (item textures included), the schematic icon pack's `pack.mcmeta`. `script/convert_resources_1_21_1.py` converts 26.x-format files (when taking data over from the 26.x port) | `datagen/` |

## Jade and JEI

Both are optional: compiled against (`compileOnly`), present in dev runs (`localRuntime`), not bundled. Versions in
`gradle.properties` (`jade_version`, `jei_version`); repositories: Modrinth's Maven (Jade) and BlameJared's (JEI and its
config library).

- Jade (`compat/jade/ElnJadePlugin.java`): the device's probe lines; the header names the device on the face looked at
  (six-node blocks) or the part under the crosshair (voxel blocks).
- JEI (`compat/jei/`): a category per machine recipe list (macerator, compressor, plate machine, magnetiser,
  separator) with the energy per run, the tree resin collector, and example cable/pipe kit recipes
  (`CableKitRecipes.examples`, `PipeKitRecipes.examples`).
- `./gradlew runVisualCheck` also screenshots Jade on two devices and JEI on the macerator and a cable kit.

## Translations

EA's texts come from the vanilla lang keys (`item.eln.*`, `block.eln.*`... in en_us.json, from datagen) and from
`I18N.tr("English text")`, whose lang key is the English text encoded. Messages the server sends to a player use
`I18N.msg` / `I18N.reason` (translated on the player's client; a server only knows English), units of measure
`I18N.unit` (lang keys `eln.unit.<prefix><unit>`, from `Utils.plotValue`). Shared items and device screens take
their names from the lang file.

A language is a table English -> translation, `tools/lang/<lang>.json` (Ukrainian: `uk_ua.json`), turned into
`src/main/resources/assets/eln/lang/<lang>.json` by `python3 tools/lang/gen_lang.py <lang>`, which also lists the texts
the table lacks (after adding or changing texts in the code, add them to the table and rerun it). Limits: lines a
dedicated server builds with `tr` (Jade's probe lines, some status texts) are in English there; in single player they
follow the client's language.

## Fixed in the 1.21.1 port

- Breaking one of a multiblock's ghost blocks left its other ghost blocks in the world, and the device vanished without
  dropping. A player breaking a ghost block now breaks the device as its main block would (1.12): the device and its
  contents drop (not in creative) and every ghost block goes. A device destroying itself otherwise (no support left,
  an explosion) also removes its ghost blocks. `ghost/GhostBlock.java`, `TransparentNodeElement.ghostBrokenByPlayer`,
  `TransparentNode.physicalSelfDestruction`; smoke tests `multiblock*`, `ghostBroken*`.
- A device broken by a player in creative dropped itself (the breaking player was never passed on). It no longer
  does, whichever block of it is broken; its contents still drop, as a vanilla chest's. `TransparentNodeBlock`.
- EA pipes could not take water from the oil pump: the pump only had the fluid capability, and EA pipes join only
  fluid-core ports (as on the boiler and the steam turbine). The pump now has an outlet with a port on each side and on
  top; it pushes its tank's water into it up to 8 bar (`OilPumpElement.HEAD_PA`, under iron pipe's 10 bar working
  pressure). New NBT keys `outletW`, `outletA`, `outletU` (old saves start with an empty outlet). Crude still leaves
  only by bucket or the capability (other mods' pipes): the fluid core carries water, steam and air. The column base,
  its segments and the flare stack have no ports either. GameTest `oil_pump_pipe_to_boiler`.

## Fuel pipes, barrels and tanks (new in this branch)

EA's own pipes are fluid-core pipes: they carry water, steam and air only, so crude and its cuts had no way between
machines but buckets. `oil/logistics/` adds two plain blocks (not EA nodes) that work through the fluid capability:

- Fuel pipe (`eln:fuel_pipe`, 6 from iron, copper, iron): joins other fuel pipes and any block with the fluid
  capability (EA machines, fuel barrels, other mods' tanks). It holds nothing; a side set to extract pulls up to 1000 mB (1 L) a
  tick from its block and hands it round the network's connected blocks in turn (`FuelPipeEntity`), so liquids never
  mix. An empty hand on a side cycles it: connected, extract, off (between two pipes: connected, off). The sides are
  block state (`north`..`down`: none, connected, extract, disabled), refreshed by the server on neighbour changes and
  every 2 s (an EA machine's node may come up after the pipe). Model (`tools/models/fuelpipe.py`, textures 64x64 in
  `tools/textures/fuel_logistics.py`): steel pipe of bore 6 px with round shading, a bolted coupling at each block edge,
  a cast fitting in the middle of the block, a yellow marking ring near it, and a red flange with an arrow on an
  extracting side.
- Fuel barrel (`eln:fuel_barrel`, iron and a bucket): a 256 L steel drum (1 L = 1000 mB, so a bucket is 1 L; a real drum is 208 L, 256 is
  rounder for the game) of one liquid, set down facing the player. Buckets fill and empty it, the comparator reads it,
  and it keeps its contents when broken (data component `eln:liquid`, loot `copy_components`). A sight gauge on the
  front shows the level.
- Storage tank (`eln:storage_tank`, 6 iron blocks and 3 barrels): a 5000 L (5 m³) horizontal tank, 3 blocks long, 2
  wide and 2 high (a real one of 5 m³ is 2.8 m long, 1.6 m across), on two saddles, with dished heads, a manhole and a
  gauge on the front head. The item places all 12 blocks (`StorageTankBlock`: `facing`, `length`, `width`, `height`)
  ahead of and to the right of the player, or nothing if they don't all fit. The controller block (length 1, the
  others' corner) holds the liquid and draws the whole tank; every block is its fluid capability and comparator.
  Breaking any block takes the whole tank and drops one item with the liquid in it (none in creative).
- The stackable 1x1 fuel tank of the first version is gone: `eln:fuel_tank` is an alias of `eln:fuel_barrel`, so placed
  ones load as barrels (with their liquid, cut to 256 L) and items become barrels.
- Units: 1 L = 1000 mB (a bucket is 1 L). The round-barrel build first counted 1 mB as 1 L (256 mB barrels, which took
  no bucket); saves now carry `units` = 1 and items `eln:liquid`. Older saves and `eln:fluid` items are converted by
  `FluidStoreEntity.fromOld`: an amount up to the old capacity in litres (256 a barrel, 5000 a tank) was litres and is
  multiplied by 1000; a larger one comes from the first build (real mB) and stays. GameTest `fuel_tank_loads_as_barrel`.
- Barrels and the tank are round: their models are built in code (geometry loader `eln:fluid_store`,
  `client/render/StoreModel`, shapes in `StoreShapes`, smooth normals). They send their tank to clients (at most every
  4 ticks) for `client/render/FluidStoreRender`, which draws the liquid's still texture and tint on the gauge glass.
  Fuel pipes don't pump a tank into itself.

Blockstates, models (JSON pointing at the loader) and loot are hand-written in `src/main/resources`; 32x32 textures by
`tools/textures/fuel_logistics.py`.
GameTests `FuelLogisticsCases`: barrel to barrel, pump to column base, a side turned off, a broken barrel's drop, a
storage tank built (capability, capacity, no room twice), a storage tank broken whole.
The creative tab now also lists the oil items (tar sand, well casing, the buckets), which were in no tab, and well
casing is in `mineable/pickaxe` (it needs the right tool, so it dropped nothing).
The boiler, the fractionating column base and segment and the flare stack have their own 16 px inventory icons (they borrowed the electric furnace's and the fuel heat furnace's): `tools/icons/vanilla/families/oil.py`, built with `python3 build.py boiler fractionating_column_base fractionating_column_segment flare_stack` in `tools/icons/vanilla` and copied into `textures/item` (the visual check's `eln-inventory-oil` shot shows them with the oil buckets).

## Metallurgy (new in this branch)

Steel from ore: a coke oven (coal to coke) and a blast furnace (ore, coke and flux to pig iron and slag), both built
by the player from refractory bricks around their controller, then an electric arc furnace on 200 V (pig iron to
steel, wearing a graphite electrode). Steam machines take steel: the boiler (steel plate) and the 200 V steam
turbine; an iron low-pressure boiler with its own safety valve keeps the 50 V steam turbine an early-game machine. The
200 V machines keep the alloy and cables stay copper. Details, numbers and NBT keys: docs/content.md, "Metallurgy".
GameTests `MetallurgyCases` (materials, coke oven with and without its shell, blast furnace smelting and its blower on
50 V, arc furnace and a used-up electrode) and `oil_low_pressure_boiler_valve`.

## In-game wiki (new in this branch)

The 1.12 wiki (key X, "Open Wiki") is back as `client/WikiScreen`, a plain 1.21.1 screen in place of 1.12's
GuiScreenEln pages. X in the world opens the index: EA's items by `wiki.Data` group (now in registration order; items
in no group, such as the oil and fuel items, under "Other") and a search box. X over a stack in an inventory opens that
item's page: its tooltip, the descriptor's own lines (`wiki.WikiInfo`, 1.12's IPlugIn: the signal processor's
expression language), its crafting grids (shapeless ones marked ⇢), smelting and blasting, the EA machines that make it
("Created by") and take it ("Can create"), a machine's whole recipe list ("Processes"), and up to 30 recipes it goes
into. Recipes come from the client's recipe manager, so they work on servers too. Clicking a stack opens its page;
Backspace, the right mouse button or the arrow go back. Shots `eln-wiki-*` in the visual check.

Above the groups the index lists example circuits (`client/WikiExamples`, new): first light, a solar panel charging a
battery, powering a machine through a fuse, stepping up to 200 V, a steam plant, a light that turns on at night, a
gasoline generator, oil to gasoline, a wind turbine, an electric oven, charging portable tools, a stair light on a
timer, a breaker protecting a line, and the FE exporter for other mods' machines (14 in all). Each page has a diagram on a grid (devices as their icons; Low and Medium Voltage
Cable, Signal Cable, iron pipe and fuel pipe as coloured lines, joined to the devices that take them), a legend,
numbered steps and the parts, all clickable. The setups follow what the GameTests build (battery minus grounded, relay
gate on its front, heater's back against what it heats, turbine under the boiler...). GameTest
`wiki_examples_resolve` checks that every item an example names exists.

Every machine page also carries a mini-guide (`wiki.Guide`, written by each machine descriptor's `WikiInfo`, new):
"Data" (nominal voltage and power, the voltage it burns out at — 1.3 x nominal, its watchdog — the temperature it
breaks at, shown in °C from the thermal limit over the 20 °C ambient, pressures, flows, tanks), "Connection" (which
side takes power, heat, signals, fluids) and "How it works". The values are read from the descriptors and the
elements' constants, so they follow the balance. All 64 machine (transparent node) descriptors have one, as do the
fuel pipe, barrel and storage tank, the lamps (bulbs and tubes), lamp sockets, lamp supplies, emergency lamps,
relays and the electrical, signal, ground and thermal cables (cables: voltage, current, loss per block, the voltage and
power they burn out at; relays: the gate's 0.7/0.3 x signal thresholds), and every other six-node part: switches,
breakers, fuse holders, diodes, resistors, capacitors, inductors, energy meters, hubs, sockets, chargers, sensors,
logic and analog chips, the signal processor, timers, redstone converters, wireless parts, the scanner and the rest
(signal parts: the 0..50 V signal range and the logic levels, low up to 0.2 x and high from 0.6 x the signal voltage).
Six-node sides are named as the player places the part (far, near, left, right; on a wall far is the top), worked out
from each descriptor's `getFrontFromPlace` and its element's connection sides. GameTest `wiki_machine_guides` checks
each machine and each visible six-node part and lamp has a guide with data and connections and no placeholder left.

Lamps showed a lifetime of 0 h: `serverNominalLife` was only set by config sharing, which this port never sends, and
1.12 filled it with seconds under an "h" label. It now starts from the lamp's own life, in hours. Shots
`eln-wiki-boiler`, `eln-wiki-boiler-guide`, `eln-wiki-pipe-guide`, `eln-wiki-cable-guide`, `eln-wiki-relay-guide`,
`eln-wiki-lamp-guide`, `eln-wiki-chip-guide`, `eln-wiki-sensor-guide`.

## GameTests

The 26.x suite runs unchanged on its own harness (`TestCase`, `TestContext`); only the registration and the context
are 1.21.1: `ElnGameTests` generates one TestFunction per case (structure `eln:floor_WxHxD`), and `GameTestContext.at`
adds 1 to y, since 1.21.1 counts test positions from the structure block, one below the structure. The power socket
case clears its wall lane, which the 1.21.1 structure's stone layer covers. The smoke tests (`mods.eln.smoke`) cover
what the port itself changed: registries and data loading, and multiblock breaking. `/elnlab` (op) builds the render
gallery and stress scenes in game.
