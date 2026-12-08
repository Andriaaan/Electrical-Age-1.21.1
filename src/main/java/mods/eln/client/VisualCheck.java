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
                    fuelScene(level);
                    shots.add(new Shot(-5.5, -58.0, -16.0, 0f, 22f, "eln-fuel-logistics", -1));
                    shots.add(new Shot(-7.5, -59.2, -12.2, 0f, 25f, "eln-fuel-jade", -1, true, null));
                    shots.add(new Shot(5.0, -58.6, -16.5, 45f, 18f, "eln-fuel-tanks", -1));
                    shots.add(new Shot(4.0, -59.4, -14.6, 0f, 28f, "eln-fuel-barrel-gauge", -1));
                    shots.add(new Shot(-3.6, -60.0, -11.0, -90f, 8f, "eln-fuel-tank-gauge", -1));
                    // a device's screen (a battery's), opened for the player as a click would
                    shots.add(new Shot(0.5, -60, -2.5, 0f, 10f, "eln-gui-battery", -1, true, null));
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

    /** Exactly amount of the liquid in the fluid store at pos (the world is kept between runs). */
    private static void setLiquid(net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.world.level.material.Fluid fluid, int amount) {
        if (!(level.getBlockEntity(pos) instanceof mods.eln.oil.logistics.FluidStoreEntity be)) return;
        be.tank.drain(Integer.MAX_VALUE, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        be.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(fluid, amount), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    }

    /** Two fuel barrels joined by fuel pipes (the first pipe extracts), with a riser; a storage tank and two barrels. */
    static void fuelScene(net.minecraft.server.level.ServerLevel level) {
        var pipe = mods.eln.oil.logistics.FuelLogistics.FUEL_PIPE.get().defaultBlockState();
        var barrel = mods.eln.oil.logistics.FuelLogistics.FUEL_BARREL.get().defaultBlockState();
        int y = -60, z = -10;
        level.setBlock(new BlockPos(-8, y, z), barrel, 3);
        level.setBlock(new BlockPos(-7, y, z), pipe.setValue(mods.eln.oil.logistics.FuelPipeBlock.WEST, mods.eln.oil.logistics.FuelPipeBlock.Side.EXTRACT), 3);
        for (int x = -6; x <= -4; x++) level.setBlock(new BlockPos(x, y, z), pipe, 3);
        level.setBlock(new BlockPos(-5, y + 1, z), pipe, 3);
        level.setBlock(new BlockPos(-5, y + 2, z), pipe, 3);
        level.setBlock(new BlockPos(-3, y, z), barrel, 3);
        level.setBlock(new BlockPos(-5, y + 3, z), barrel, 3);
        // a storage tank (along +x from x = -1) 60 % full of gasoline, and barrels of water and crude in front of it
        var st = mods.eln.oil.logistics.FuelLogistics.STORAGE_TANK.get();
        st.build(level, new BlockPos(1, y, z - 1), net.minecraft.core.Direction.WEST);
        setLiquid(level, new BlockPos(0, y, z - 1), mods.eln.oil.Oil.Cut.GASOLINE.source.get(), 3000);
        var south = barrel.setValue(mods.eln.oil.logistics.FuelBarrelBlock.FACING, net.minecraft.core.Direction.NORTH);
        level.setBlock(new BlockPos(3, y, z - 3), south, 3);
        level.setBlock(new BlockPos(4, y, z - 3), south, 3);
        setLiquid(level, new BlockPos(3, y, z - 3), net.minecraft.world.level.material.Fluids.WATER, 160);
        setLiquid(level, new BlockPos(4, y, z - 3), mods.eln.oil.Oil.CRUDE.get(), 80);
        setLiquid(level, new BlockPos(-8, y, z), mods.eln.oil.Oil.CRUDE.get(), 256);
        setLiquid(level, new BlockPos(-3, y, z), mods.eln.oil.Oil.CRUDE.get(), 0);
        setLiquid(level, new BlockPos(-5, y + 3, z), mods.eln.oil.Oil.CRUDE.get(), 0);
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
        if (mc.screen != null && !s.name().equals("eln-gui-battery")) mc.setScreen(null);
        if (s.action() != null) mc.execute(s.action());
        step = 3;
        wait = 60;   // chunks, meshes and renders settle
    }
}
