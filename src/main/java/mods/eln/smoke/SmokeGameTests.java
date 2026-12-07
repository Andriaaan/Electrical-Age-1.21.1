package mods.eln.smoke;

import mods.eln.Eln;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * 1.21.1 smoke tests (the 26.x GameTest suite in mods.eln.gametest is not ported yet): the world loads with EA's data
 * (recipes, tags, loot tables, worldgen), EA's registries are filled, and a device placed in the world gets its node.
 * Run headless with ./gradlew runGameTestServer.
 */
@GameTestHolder(Eln.MODID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {
    private SmokeGameTests() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterGameTestsEvent.class, e -> e.register(SmokeGameTests.class));
    }

    /** Registries: blocks and items of every device; recipes parsed from EA's data (crafting, smelting, kits). */
    @GameTest(template = "floor_3x4x3")
    public static void registriesAndRecipes(GameTestHelper h) {
        long items = BuiltInRegistries.ITEM.keySet().stream().filter(k -> k.getNamespace().equals(Eln.MODID)).count();
        long blocks = BuiltInRegistries.BLOCK.keySet().stream().filter(k -> k.getNamespace().equals(Eln.MODID)).count();
        var rm = h.getLevel().getRecipeManager();
        long crafting = rm.getAllRecipesFor(RecipeType.CRAFTING).stream().filter(r -> r.id().getNamespace().equals(Eln.MODID)).count();
        long smelting = rm.getAllRecipesFor(RecipeType.SMELTING).stream().filter(r -> r.id().getNamespace().equals(Eln.MODID)).count();
        Eln.LOG.info("smoke: {} items, {} blocks, {} crafting and {} smelting recipes", items, blocks, crafting, smelting);
        h.assertTrue(items > 300, "EA items registered: " + items);
        h.assertTrue(blocks > 50, "EA blocks registered: " + blocks);
        h.assertTrue(crafting > 300, "EA crafting recipes loaded: " + crafting);
        h.assertTrue(smelting > 5, "EA smelting recipes loaded: " + smelting);
        h.succeed();
    }

    /** A placed device (the FE exporter block) has a node on the server after a tick. */
    @GameTest(template = "floor_3x4x3")
    public static void placedDeviceHasNode(GameTestHelper h) {
        var block = mods.eln.registry.ElnRegistry.TRANSPARENT_BLOCKS.get(0).get();
        var pos = new net.minecraft.core.BlockPos(1, 1, 1);
        h.setBlock(pos, block);
        h.succeedWhen(() -> {
            var be = h.getBlockEntity(pos);
            h.assertTrue(be instanceof mods.eln.node.NodeBlockEntity, "block entity is " + be);
        });
    }

    /** The 2x3 solar panel (a multiblock: its node and ghost blocks) placed by a player at rel (1, 1, 1). */
    private static net.minecraft.core.BlockPos placeSolar(GameTestHelper h) {
        var d = Eln.transparentNodeItem.all().values().stream().filter(x -> x.name.equals("2x3 Solar Panel")).findFirst().orElseThrow();
        var level = h.getLevel();
        var at = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        for (var f : net.minecraft.core.BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 4, 4)))
            level.setBlockAndUpdate(f, (f.getY() < at.getY() ? net.minecraft.world.level.block.Blocks.STONE
                : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState());
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var node = ((mods.eln.node.transparent.TransparentNodeItem) d.parentItem).placeAt(d.newItemStack(), player, level, at,
            mods.eln.misc.Direction.YN);
        h.assertTrue(node != null, "2x3 solar panel placed: " + d.checkCanPlace(new mods.eln.misc.Coordonate(at, level),
            d.getFrontFromPlace(mods.eln.misc.Direction.YN, player)) + ", here " + level.getBlockState(at));
        return node.coordonate.pos();
    }

    /** Ghost blocks within the panel's reach. */
    private static int ghosts(GameTestHelper h, net.minecraft.core.BlockPos node) {
        int n = 0;
        for (var p : net.minecraft.core.BlockPos.betweenClosed(node.offset(-4, -2, -4), node.offset(4, 4, 4)))
            if (h.getLevel().getBlockState(p).is(mods.eln.registry.ElnRegistry.GHOST_BLOCK.get())) n++;
        return n;
    }

    /** Dropped 2x3 solar panels around the node. */
    private static int droppedPanels(GameTestHelper h, net.minecraft.core.BlockPos node) {
        int n = 0;
        for (var e : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(node).inflate(6)))
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath().equals("2x3_solar_panel"))
                n += e.getItem().getCount();
        return n;
    }

    /** A ghost block of the panel at node. */
    private static net.minecraft.core.BlockPos aGhost(GameTestHelper h, net.minecraft.core.BlockPos node) {
        for (var p : net.minecraft.core.BlockPos.betweenClosed(node.offset(-4, -2, -4), node.offset(4, 4, 4)))
            if (h.getLevel().getBlockState(p).is(mods.eln.registry.ElnRegistry.GHOST_BLOCK.get())) return p.immutable();
        throw new IllegalStateException("no ghost block");
    }

    private static boolean nodeGone(GameTestHelper h, net.minecraft.core.BlockPos node) {
        return mods.eln.node.NodeManager.instance.getNodeFromCoordonate(new mods.eln.misc.Coordonate(node, h.getLevel())) == null;
    }

    /** Removing a multiblock's main block takes its ghost blocks with it. */
    @GameTest(template = "floor_3x4x3")
    public static void multiblockRemoved(GameTestHelper h) {
        var node = placeSolar(h);
        int before = ghosts(h, node);
        h.assertTrue(before > 0, "ghost blocks placed: " + before);
        h.getLevel().removeBlock(node, false);
        int left = ghosts(h, node);
        h.assertTrue(left == 0, left + " of " + before + " ghost blocks left after removing the main block");
        h.assertTrue(nodeGone(h, node), "node removed");
        h.succeed();
    }

    /** A survival player breaking a multiblock's main block. */
    @GameTest(template = "floor_3x4x3")
    public static void multiblockBrokenByPlayer(GameTestHelper h) {
        var node = placeSolar(h);
        int before = ghosts(h, node);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.gameMode.destroyBlock(node);
        int left = ghosts(h, node);
        h.assertTrue(left == 0, left + " of " + before + " ghost blocks left after a player broke the main block");
        h.assertTrue(h.getLevel().getBlockState(node).isAir(), "main block gone: " + h.getLevel().getBlockState(node));
        h.assertTrue(nodeGone(h, node), "node removed");
        h.assertTrue(droppedPanels(h, node) == 1, "the panel dropped: " + droppedPanels(h, node));
        h.succeed();
    }

    /** A survival player breaking one of the ghost blocks breaks the device as its main block would: it drops (1.12). */
    @GameTest(template = "floor_3x4x3")
    public static void ghostBrokenByPlayer(GameTestHelper h) {
        var node = placeSolar(h);
        int before = ghosts(h, node);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.gameMode.destroyBlock(aGhost(h, node));
        int left = ghosts(h, node);
        h.assertTrue(left == 0, left + " of " + before + " ghost blocks left after a player broke one");
        h.assertTrue(h.getLevel().getBlockState(node).isAir(), "main block gone: " + h.getLevel().getBlockState(node));
        h.assertTrue(nodeGone(h, node), "node removed");
        h.assertTrue(droppedPanels(h, node) == 1, "the panel dropped: " + droppedPanels(h, node));
        h.succeed();
    }

    /** In creative, breaking a ghost block removes the device without dropping it. */
    @GameTest(template = "floor_3x4x3")
    public static void ghostBrokenInCreative(GameTestHelper h) {
        var node = placeSolar(h);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        try {
            player.gameMode.destroyBlock(aGhost(h, node));
        } finally {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        }
        h.assertTrue(ghosts(h, node) == 0, ghosts(h, node) + " ghost blocks left");
        h.assertTrue(nodeGone(h, node), "node removed");
        h.assertTrue(droppedPanels(h, node) == 0, "nothing dropped in creative: " + droppedPanels(h, node));
        h.succeed();
    }

    /** In creative, breaking the main block removes the device without dropping it, as a ghost block. */
    @GameTest(template = "floor_3x4x3")
    public static void multiblockBrokenInCreative(GameTestHelper h) {
        var node = placeSolar(h);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        try {
            player.gameMode.destroyBlock(node);
        } finally {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        }
        h.assertTrue(ghosts(h, node) == 0, ghosts(h, node) + " ghost blocks left");
        h.assertTrue(nodeGone(h, node), "node removed");
        h.assertTrue(droppedPanels(h, node) == 0, "nothing dropped in creative: " + droppedPanels(h, node));
        h.succeed();
    }
}
