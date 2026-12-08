package mods.eln.oil.logistics;

import mods.eln.Eln;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Fuel pipes, fuel barrels and storage tanks: plain blocks (not EA nodes) that move and store any liquid through the fluid
 * capability. EA's own pipes carry water and steam in the fluid core; crude and its cuts go by these.
 */
public final class FuelLogistics {
    private FuelLogistics() {
    }

    static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Eln.MODID);
    static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Eln.MODID);

    /** A fuel barrel's or storage tank's item contents in mB (1 L = 1000 mB; the tank, kept when the block is broken). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> LIQUID =
        COMPONENTS.registerComponentType("liquid", b -> b.persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC));
    /**
     * The contents as earlier builds wrote them (read only, see FluidStoreEntity.fromOld): the round-barrel build counted
     * 1 mB as 1 L; the first one in real mB.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> FLUID =
        COMPONENTS.registerComponentType("fluid", b -> b.persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC));

    public static DeferredBlock<FuelPipeBlock> FUEL_PIPE;
    public static DeferredItem<FuelPipeBlock.Item> FUEL_PIPE_ITEM;
    public static DeferredBlock<FuelBarrelBlock> FUEL_BARREL;
    public static DeferredItem<FluidStoreItem> FUEL_BARREL_ITEM;
    public static DeferredBlock<StorageTankBlock> STORAGE_TANK;
    public static DeferredItem<StorageTankItem> STORAGE_TANK_ITEM;
    public static DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageTankEntity>> STORAGE_TANK_ENTITY;
    public static DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelPipeEntity>> FUEL_PIPE_ENTITY;
    public static DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelBarrelEntity>> FUEL_BARREL_ENTITY;

    /** Blocks and items go into the oil registers (registered by Oil.register after this). */
    public static void register(IEventBus modBus, mods.eln.registry.ElnBlocks blocks, mods.eln.registry.ElnItems items) {
        FUEL_PIPE = blocks.registerBlock("fuel_pipe", FuelPipeBlock::new, p -> p.mapColor(MapColor.METAL).strength(1.5f, 6f)
            .sound(SoundType.COPPER).noOcclusion().forceSolidOn());
        FUEL_PIPE_ITEM = items.registerItem("fuel_pipe", p -> new FuelPipeBlock.Item(FUEL_PIPE.get(), p), p -> p);
        FUEL_BARREL = blocks.registerBlock("fuel_barrel", FuelBarrelBlock::new, p -> p.mapColor(MapColor.COLOR_RED).strength(2.5f, 6f)
            .sound(SoundType.METAL).noOcclusion());
        FUEL_BARREL_ITEM = items.registerItem("fuel_barrel", p -> new FluidStoreItem(FUEL_BARREL.get(), p, FuelBarrelEntity.OLD_LITRES,
            "Holds 256 L of one liquid; keeps it when broken"), p -> p.stacksTo(16));
        STORAGE_TANK = blocks.registerBlock("storage_tank", StorageTankBlock::new, p -> p.mapColor(MapColor.SNOW).strength(3f, 6f)
            .sound(SoundType.METAL).noOcclusion().isViewBlocking((s, l, pos) -> false).isSuffocating((s, l, pos) -> false));
        STORAGE_TANK_ITEM = items.registerItem("storage_tank", p -> new StorageTankItem(STORAGE_TANK.get(), p, StorageTankEntity.OLD_LITRES,
            "Holds 5000 L (5 m³) of one liquid; keeps it when broken", "Takes 3 blocks ahead, 2 to the right, 2 up"), p -> p.stacksTo(1));
        // the stackable fuel tank of before (never released) is gone: tanks already placed become barrels
        var old = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Eln.MODID, "fuel_tank");
        var barrel = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Eln.MODID, "fuel_barrel");
        blocks.addAlias(old, barrel);
        items.addAlias(old, barrel);
        BLOCK_ENTITIES.addAlias(old, barrel);
        FUEL_PIPE_ENTITY = BLOCK_ENTITIES.register("fuel_pipe", () -> BlockEntityType.Builder.of(FuelPipeEntity::new, FUEL_PIPE.get()).build(null));
        FUEL_BARREL_ENTITY = BLOCK_ENTITIES.register("fuel_barrel", () -> BlockEntityType.Builder.of(FuelBarrelEntity::new, FUEL_BARREL.get()).build(null));
        STORAGE_TANK_ENTITY = BLOCK_ENTITIES.register("storage_tank", () -> BlockEntityType.Builder.of(StorageTankEntity::new, STORAGE_TANK.get()).build(null));
        BLOCK_ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener(RegisterCapabilitiesEvent.class, e ->
            e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FUEL_BARREL_ENTITY.get(), (be, side) -> be.tank));
        modBus.addListener(RegisterCapabilitiesEvent.class, e ->
            e.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, be, side) -> StorageTankBlock.handler(level, pos, state), STORAGE_TANK.get()));
    }
}
