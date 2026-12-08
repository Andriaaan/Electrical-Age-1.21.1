package mods.eln.metallurgy;

import mods.eln.Eln;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Iron and steel making (new in this port): coke from the coke oven, pig iron from the blast furnace, steel from the
 * electric arc furnace. Both furnaces are built from refractory bricks around their controller. Plain items and one
 * plain block; the machines are EA transparent nodes (registered with the other devices).
 */
public final class Metallurgy {
    private Metallurgy() {
    }

    static final mods.eln.registry.ElnBlocks BLOCKS = new mods.eln.registry.ElnBlocks(Eln.MODID);
    static final mods.eln.registry.ElnItems ITEMS = new mods.eln.registry.ElnItems(Eln.MODID);

    /** Coke burns twice as long as coal in a furnace (it is coal with the volatiles baked out). */
    public static final int COKE_BURN_TICKS = 3200;
    /** A graphite electrode lasts this many steel ingots in the arc furnace. */
    public static final int ELECTRODE_USES = 64;

    public static DeferredItem<Item> COKE, PIG_IRON, STEEL_INGOT, STEEL_PLATE, SLAG, FIRE_CLAY, REFRACTORY_BRICK, GRAPHITE_ELECTRODE;
    public static DeferredBlock<Block> REFRACTORY_BRICKS;
    public static DeferredItem<net.minecraft.world.item.BlockItem> REFRACTORY_BRICKS_ITEM;

    /** The metallurgy items, for the creative tab (in registration order). */
    public static java.util.Collection<net.neoforged.neoforge.registries.DeferredHolder<Item, ? extends Item>> items() {
        return ITEMS.getEntries();
    }

    public static void register(IEventBus modBus) {
        FIRE_CLAY = ITEMS.registerSimpleItem("fire_clay");
        REFRACTORY_BRICK = ITEMS.registerSimpleItem("refractory_brick");
        REFRACTORY_BRICKS = BLOCKS.registerSimpleBlock("refractory_bricks", p -> p.mapColor(MapColor.SAND)
            .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(2.5f, 8f).sound(SoundType.STONE));
        REFRACTORY_BRICKS_ITEM = ITEMS.registerSimpleBlockItem(REFRACTORY_BRICKS);
        COKE = ITEMS.registerItem("coke", p -> new Item(p) {
            @Override
            public int getBurnTime(ItemStack stack, RecipeType<?> type) {
                return COKE_BURN_TICKS;
            }
        });
        PIG_IRON = ITEMS.registerSimpleItem("pig_iron");
        STEEL_INGOT = ITEMS.registerSimpleItem("steel_ingot");
        STEEL_PLATE = ITEMS.registerSimpleItem("steel_plate");
        SLAG = ITEMS.registerSimpleItem("slag");
        GRAPHITE_ELECTRODE = ITEMS.registerItem("graphite_electrode", Item::new, p -> p.durability(ELECTRODE_USES));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
