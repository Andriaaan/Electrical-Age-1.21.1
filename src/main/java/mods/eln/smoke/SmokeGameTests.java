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
}
