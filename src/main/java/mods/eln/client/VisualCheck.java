package mods.eln.client;

import mods.eln.Eln;
import mods.eln.smoke.Gallery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

/**
 * Development check of the renders, run with -Deln.visualCheck (./gradlew runVisualCheck): from the title screen it
 * creates a flat creative world, builds the device gallery, takes screenshots of each row and of devices held in hand
 * (screenshots/eln-*.png in the run directory), then quits. Not active in normal play.
 */
final class VisualCheck {
    private VisualCheck() {
    }

    static void install() {
        if (System.getProperty("eln.visualCheck") == null) return;
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    /** A camera: position, look (yaw, pitch), screenshot name; or an item to hold instead (slot >= 0). */
    record Shot(double x, double y, double z, float yaw, float pitch, String name, int slot, boolean gui, Runnable action) {
        Shot(double x, double y, double z, float yaw, float pitch, String name, int slot) {
            this(x, y, z, yaw, pitch, name, slot, slot >= 0, null);
        }
    }

    private static int step, wait;
    private static final List<Shot> shots = new ArrayList<>();
    /** Shots that open a device's screen, as a click would: the device by shot name. */
    private static final java.util.Map<String, java.util.function.Supplier<mods.eln.node.transparent.TransparentNodeElement>> guis = new java.util.HashMap<>();

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (wait > 0) {
            wait--;
            return;
        }
        switch (step) {
            case 0 -> {
                // the title screen, or the first-launch onboarding screen before it; resources loaded
                if (mc.level != null || mc.getOverlay() != null || mc.screen == null) return;
                var settings = new LevelSettings("eln_visual_check", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                    new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("eln_visual_check", settings, new WorldOptions(1L, false, false),
                    ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                    mc.screen);
                step = 1;
            }
            case 1 -> {
                if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
                var server = mc.getSingleplayerServer();
                BlockPos origin = new BlockPos(8, -60, 8);
                step = 100;   // until the server thread has built the gallery
                server.execute(() -> {
                    var level = server.overworld();
                    level.setDayTime(6000);
                    level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                    level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
                    var rows = Gallery.build(level, origin);
                    for (Gallery.Row r : rows) {
                        double cx = (r.x0() + r.x1()) / 2.0 + 0.5;
                        double back = r.big() ? 14 : 5, up = r.big() ? 7 : 3.5;
                        shots.add(new Shot(cx, origin.getY() + up, r.z() - back, 0f, r.big() ? 25f : 35f,
                            "eln-row-" + shots.size(), -1));
                    }
                    // Jade: looking at the first device of the first big row, and of the first small row
                    var bigRow = rows.stream().filter(Gallery.Row::big).findFirst().orElseThrow();
                    shots.add(new Shot(bigRow.x0() + 0.5, origin.getY() + 1.2, bigRow.z() - 2.5, 0f, 30f, "eln-jade-transparent", -1, true, null));
                    var smallRow = rows.get(0);
                    shots.add(new Shot(smallRow.x0() + 0.5, origin.getY() + 1.0, smallRow.z() - 1.0, 0f, 50f, "eln-jade-six", -1, true, null));
                    if (net.neoforged.fml.ModList.get().isLoaded("jei")) {
                        var dust = Eln.maceratorRecipes.getRecipes().isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY
                            : Eln.maceratorRecipes.getRecipes().get(0).output[0];
                        var kit = mods.eln.registry.ElnRegistry.CABLE_KITS.get(1).get().getDefaultInstance();
                        shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-jei-macerator", -1, true,
                            () -> mods.eln.compat.jei.ElnJeiPlugin.showRecipesFor(dust)));
                        shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-jei-macerator-category", -1, true,
                            () -> mods.eln.compat.jei.ElnJeiPlugin.showMachine("macerator")));
                        shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-jei-cable-kit", -1, true,
                            () -> mods.eln.compat.jei.ElnJeiPlugin.showRecipesFor(kit)));
                    }
                    // fuel pipes and barrels: barrel, an extracting pipe, a riser, barrel; Jade on the full barrel
                    mods.eln.gametest.FuelScene.build(level, new BlockPos(-8, -60, -10));
                    shots.add(new Shot(-5.5, -58.0, -16.0, 0f, 22f, "eln-fuel-logistics", -1));
                    shots.add(new Shot(-7.5, -59.2, -12.2, 0f, 25f, "eln-fuel-jade", -1, true, null));
                    shots.add(new Shot(5.0, -58.6, -16.5, 45f, 18f, "eln-fuel-tanks", -1));
                    shots.add(new Shot(4.0, -59.4, -14.6, 0f, 28f, "eln-fuel-barrel-gauge", -1));
                    shots.add(new Shot(-3.6, -60.0, -11.0, -90f, 8f, "eln-fuel-tank-gauge", -1));
                    shots.add(new Shot(-6.2, -59.0, -12.0, -20f, 30f, "eln-fuel-pipe-close", -1));
                    // the wiki: the index, a machine's page, the fuel barrel's page
                    var macerator = Eln.transparentNodeItem.all().get(mods.eln.gametest.LabCommands.transparentId("50V Macerator")).newItemStack();
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-index", -1, true, () -> mc.setScreen(new WikiScreen(null, null))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-macerator", -1, true, () -> mc.setScreen(new WikiScreen(null, macerator))));
                    var boiler = Eln.transparentNodeItem.all().get(mods.eln.gametest.LabCommands.transparentId("Boiler")).newItemStack();
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-boiler", -1, true, () -> mc.setScreen(WikiScreen.scrolled(boiler, 0))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-boiler-guide", -1, true, () -> mc.setScreen(WikiScreen.scrolled(boiler, 120))));
                    // lamps, relays and cables have guides too
                    net.minecraft.world.item.ItemStack lvCable = net.minecraft.world.item.ItemStack.EMPTY, relay = lvCable, lamp = lvCable, chip = lvCable, sensor = lvCable;
                    for (var d : Eln.sixNodeItem.all().values()) {
                        if (lvCable.isEmpty() && d instanceof mods.eln.sixnode.electricalcable.ElectricalCableDescriptor c && !c.signalWire) lvCable = d.newItemStack();
                        if (relay.isEmpty() && d instanceof mods.eln.sixnode.electricalrelay.ElectricalRelayDescriptor) relay = d.newItemStack();
                        if (chip.isEmpty() && d.getClass().getSimpleName().equals("LogicGateDescriptor")) chip = d.newItemStack();
                        if (sensor.isEmpty() && d instanceof mods.eln.sixnode.electricalsensor.ElectricalSensorDescriptor) sensor = d.newItemStack();
                    }
                    for (var d : Eln.sharedItem.all().values())
                        if (lamp.isEmpty() && d instanceof mods.eln.item.LampDescriptor l) lamp = l.newItemStack(1);
                    final net.minecraft.world.item.ItemStack cableShot = lvCable, relayShot = relay, lampShot = lamp, chipShot = chip, sensorShot = sensor;
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-cable-guide", -1, true, () -> mc.setScreen(WikiScreen.scrolled(cableShot, 40))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-relay-guide", -1, true, () -> mc.setScreen(WikiScreen.scrolled(relayShot, 20))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-lamp-guide", -1, true, () -> mc.setScreen(WikiScreen.scrolled(lampShot, 60))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-chip-guide", -1, true, () -> mc.setScreen(WikiScreen.scrolled(chipShot, 40))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-sensor-guide", -1, true, () -> mc.setScreen(WikiScreen.scrolled(sensorShot, 30))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-pipe-guide", -1, true,
                        () -> mc.setScreen(WikiScreen.scrolled(mods.eln.oil.logistics.FuelLogistics.FUEL_PIPE_ITEM.get().getDefaultInstance(), 90))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-barrel", -1, true,
                        () -> mc.setScreen(new WikiScreen(null, mods.eln.oil.logistics.FuelLogistics.FUEL_BARREL_ITEM.get().getDefaultInstance()))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-example-light", -1, true, () -> mc.setScreen(WikiScreen.atExample(0))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-example-steam", -1, true, () -> mc.setScreen(WikiScreen.atExample(4))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-example-night", -1, true, () -> mc.setScreen(WikiScreen.atExample(5))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-example-timer", -1, true, () -> mc.setScreen(WikiScreen.atExample(11))));
                    // the inventory: every oil liquid's bucket and the oil machines' icons
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-inventory-oil", -1, true,
                        () -> {
                            mc.getToasts().clear();   // (the movement tutorial covers the top right)
                            mc.setScreen(new IconSheet(mc.player.getInventory()));
                        }));
                    // a device's screen (a battery's), opened for the player as a click would
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-gui-battery", -1, true, null));
                    // metallurgy: the furnaces in their brick shells, Jade on the blast furnace, their screens, the wiki
                    BlockPos mo = new BlockPos(-40, -60, -20);
                    mods.eln.gametest.MetallurgyScene.build(level, mo);
                    shots.add(new Shot(mo.getX() + 8.5, mo.getY() + 4.5, mo.getZ() - 11, 0f, 18f, "eln-metallurgy", -1));
                    shots.add(new Shot(mo.getX() + 3.5, mo.getY() + 2.6, mo.getZ() - 4.5, -15f, 22f, "eln-metallurgy-ovens", -1));
                    shots.add(new Shot(mo.getX() + 13.0, mo.getY() + 1.2, mo.getZ() - 3.2, 15f, 20f, "eln-metallurgy-arc", -1));
                    shots.add(new Shot(mo.getX() + 6.5, mo.getY() + 0.2, mo.getZ() - 2.4, 0f, 18f, "eln-metallurgy-jade", -1, true, null));
                    var bf = Eln.transparentNodeItem.all().get(mods.eln.gametest.LabCommands.transparentId("Blast Furnace")).newItemStack();
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-blast-furnace", -1, true, () -> mc.setScreen(WikiScreen.scrolled(bf, 0))));
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-wiki-blast-furnace-guide", -1, true, () -> mc.setScreen(WikiScreen.scrolled(bf, 110))));
                    guis.put("eln-gui-coke-oven", () -> mods.eln.gametest.MetallurgyScene.oven);
                    guis.put("eln-gui-blast-furnace", () -> mods.eln.gametest.MetallurgyScene.blast);
                    guis.put("eln-gui-arc-furnace", () -> mods.eln.gametest.MetallurgyScene.arc);
                    for (String g : new String[]{"eln-gui-coke-oven", "eln-gui-blast-furnace", "eln-gui-arc-furnace"})
                        shots.add(new Shot(0, 0, 0, 0f, 0f, g, -1, true, null));
                    List<net.minecraft.world.item.ItemStack> metal = new ArrayList<>();
                    mods.eln.metallurgy.Metallurgy.items().forEach(i -> metal.add(i.get().getDefaultInstance()));
                    for (String n : new String[]{"Coke Oven", "Blast Furnace", "Electric Arc Furnace", "Low Pressure Boiler", "Boiler"})
                        metal.add(Eln.transparentNodeItem.all().get(mods.eln.gametest.LabCommands.transparentId(n)).newItemStack());
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-inventory-metallurgy", -1, true,
                        () -> mc.setScreen(new IconSheet(metal))));
                    shots.add(new Shot(0, 0, 0, 0, 0, "eln-hand-transparent", 0));
                    shots.add(new Shot(0, 0, 0, 0, 0, "eln-hand-six", 1));
                    ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    var six = Eln.sixNodeItem.all().values().iterator().next();
                    var big = Eln.transparentNodeItem.all().values().stream().skip(10).findFirst().orElseThrow();
                    sp.getInventory().setItem(0, big.newItemStack());
                    sp.getInventory().setItem(1, six.newItemStack());
                    sp.getInventory().setItem(2, mods.eln.oil.logistics.FuelLogistics.FUEL_BARREL_ITEM.get().getDefaultInstance());
                    sp.getInventory().setItem(3, mods.eln.oil.logistics.FuelLogistics.STORAGE_TANK_ITEM.get().getDefaultInstance());
                    int slot = 9;
                    sp.getInventory().setItem(slot++, mods.eln.oil.Oil.CRUDE_BUCKET.get().getDefaultInstance());
                    for (var c : mods.eln.oil.Oil.Cut.values())
                        if (c.bucket) sp.getInventory().setItem(slot++, c.bucketItem.get().getDefaultInstance());
                    slot = 18;
                    for (String n : new String[]{"Boiler", "Fractionating Column Base", "Fractionating Column Segment", "Flare Stack",
                        "50V Oil Pump", "50V Electric Heater", "50V Steam Turbine"})
                        sp.getInventory().setItem(slot++, Eln.transparentNodeItem.all().get(mods.eln.gametest.LabCommands.transparentId(n)).newItemStack());
                    step = 2;
                });
            }
            case 2 -> next(mc);
            case 3 -> {
                Shot s = shots.remove(0);
                Screenshot.grab(mc.gameDirectory, s.name() + ".png", mc.getMainRenderTarget(),
                    c -> Eln.LOG.info("visual check: {}", c.getString()));
                step = 2;
                wait = 2;
            }
            default -> {
            }
        }
    }

    private static void next(Minecraft mc) {
        if (shots.isEmpty()) {
            Eln.LOG.info("visual check: done");
            mc.stop();
            return;
        }
        Shot s = shots.get(0);
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
            if (guis.containsKey(s.name())) {
                var t = guis.get(s.name()).get().node;
                var c = t.coordonate;
                sp.teleportTo(server.overworld(), c.x + 0.5, c.y, c.z - 2.5, 0f, 30f);
                mods.eln.node.NodeMenus.open(t, sp, mods.eln.misc.Direction.YP);
                return;
            }
            if (s.name().equals("eln-gui-battery")) {
                for (var n : new java.util.ArrayList<>(mods.eln.node.NodeManager.instance.getNodes()))
                    if (n instanceof mods.eln.node.transparent.TransparentNode t
                        && t.element instanceof mods.eln.transparentnode.battery.BatteryElement) {
                        var c = t.coordonate;
                        sp.teleportTo(server.overworld(), c.x + 0.5, c.y, c.z - 2.5, 0f, 30f);   // (menus close out of reach)
                        mods.eln.node.NodeMenus.open(t, sp, mods.eln.misc.Direction.YP);
                        break;
                    }
                return;
            }
            if (s.slot() >= 0) {
                sp.getInventory().selected = s.slot();
                sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(s.slot()));
                sp.teleportTo(server.overworld(), 0.5, -60, -2.5, 0f, 10f);
            } else sp.teleportTo(server.overworld(), s.x(), s.y(), s.z(), s.yaw(), s.pitch());
        });
        mc.options.hideGui = !s.gui();
        // a device's screen closes through the player, so the server closes its menu too (left open there, the server
        // closes it later, and with it whatever screen is up then)
        if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> && !s.name().startsWith("eln-gui-"))
            mc.player.closeContainer();
        if (mc.screen != null && !s.name().startsWith("eln-gui-")) mc.setScreen(null);
        if (s.action() != null) mc.execute(s.action());
        step = 3;
        wait = 60;   // chunks, meshes and renders settle
    }

    /** The items in the player's inventory slots 9..35, or a given list, drawn three times their size with their names (icons check). */
    static final class IconSheet extends net.minecraft.client.gui.screens.Screen {
        final net.minecraft.world.entity.player.Inventory inv;
        final List<net.minecraft.world.item.ItemStack> list;

        IconSheet(net.minecraft.world.entity.player.Inventory inv) {
            super(net.minecraft.network.chat.Component.literal("icons"));
            this.inv = inv;
            this.list = null;
        }

        /** These items instead of the inventory's. */
        IconSheet(List<net.minecraft.world.item.ItemStack> list) {
            super(net.minecraft.network.chat.Component.literal("icons"));
            this.inv = null;
            this.list = list;
        }

        @Override
        public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0xFF8B8B8B);
            int per = Math.max(1, (width - 6) / 84), n = 0;
            int end = list != null ? list.size() : 36;
            for (int i = list != null ? 0 : 9; i < end; i++) {
                var st = list != null ? list.get(i) : inv.getItem(i);
                if (st.isEmpty()) continue;
                if (list == null && i == 18 && n % per != 0) n += per - n % per;   // the machines on a row of their own
                int x = 6 + (n % per) * 84, y = 4 + (n / per) * 78;
                g.pose().pushPose();
                g.pose().translate(x + 18, y, 0);
                g.pose().scale(3, 3, 1);
                g.renderItem(st, 0, 0);
                g.pose().popPose();
                var lines = font.split(st.getHoverName(), 82);
                for (int l = 0; l < lines.size() && l < 3; l++) g.drawString(font, lines.get(l), x, y + 50 + l * 9, 0xFFFFFF);
                n++;
            }
        }
    }
}
