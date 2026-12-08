package mods.eln.client;

import mods.eln.Eln;
import mods.eln.misc.UtilsClient;
import mods.eln.network.ElnNet;
import mods.eln.node.six.SixNodeRender;
import mods.eln.node.transparent.TransparentNodeRender;
import mods.eln.registry.ElnRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** EA's client entry point (1.12 ClientProxy): renderers, the client side of the EA protocol, frame refresh (P3). */
@Mod(value = Eln.MODID, dist = Dist.CLIENT)
public final class ElnClient {
    public ElnClient(IEventBus modBus) {
        ElnNet.clientHandler = ClientPacketHandler::packetRx;
        mods.eln.sound.SoundCommand.clientPlayer = mods.eln.sound.SoundClient::play;
        UtilsClient.hooks = new ClientHooks();
        ClientRenders.registerAll();
        // oil: crude and lake oil in the oil textures, opaque (AdventurAgent: tinted water textures let the lake bed show
        // through); each cut and steam in its own coloured textures (tools/textures/fluids.py): tinted water made them
        // all look pale and see-through
        modBus.addListener(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent.class, e -> {
            e.registerFluidType(fluid("eln", "block/oil_still", "eln", "block/oil_flow", 0xFFFFFFFF), mods.eln.oil.Oil.CRUDE_TYPE.get());
            for (var c : mods.eln.oil.Oil.Cut.values())
                e.registerFluidType(fluid("eln", "block/" + c.id + "_still", "eln", "block/" + c.id + "_flow", 0xFFFFFFFF), c.type.get());
            e.registerFluidType(fluid("eln", "block/steam_still", "eln", "block/steam_flow", 0xFFFFFFFF), mods.eln.oil.Oil.STEAM_TYPE.get());
            // the 3D device items (item models with a builtin/entity base: assets/eln/models/item/device_*.json)
            java.util.List<net.minecraft.world.item.Item> devices = new java.util.ArrayList<>();
            for (var h : ElnRegistry.ALL_ITEMS) if (h.get() instanceof mods.eln.generic.IDescriptorItem) devices.add(h.get());
            e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                @Override
                public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return mods.eln.client.render.ElnItemRenderer.get();
                }
            }, devices.toArray(new net.minecraft.world.item.Item[0]));
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, e -> {
            e.registerBlockEntityRenderer(ElnRegistry.SIX_NODE_ENTITY.get(), ctx -> new SixNodeRender<>());
            e.registerBlockEntityRenderer(ElnRegistry.TRANSPARENT_NODE_ENTITY.get(), ctx -> new TransparentNodeRender());
            // voxel nodes: parts baked in the chunk mesh by VoxelModel; six-node elements hosted there drawn as in six-node blocks
            e.registerBlockEntityRenderer(ElnRegistry.VOXEL_NODE_ENTITY.get(), ctx -> new SixNodeRender<>());
            // fuel barrels and storage tanks: the liquid's level in their sight gauges
            e.registerBlockEntityRenderer(mods.eln.oil.logistics.FuelLogistics.FUEL_BARREL_ENTITY.get(), ctx -> new mods.eln.client.render.FluidStoreRender<>());
            e.registerBlockEntityRenderer(mods.eln.oil.logistics.FuelLogistics.STORAGE_TANK_ENTITY.get(), ctx -> new mods.eln.client.render.FluidStoreRender<>());
            // every entity type needs a renderer: the client crashes on one without (thunderstorm replicators)
            e.registerEntityRenderer(ElnRegistry.REPLICATOR.get(), mods.eln.client.entity.ReplicatorRenderer::new);
        });
        modBus.addListener(net.neoforged.neoforge.client.event.ModelEvent.RegisterGeometryLoaders.class,
            e -> {
                e.register(mods.eln.client.render.VoxelModel.ID, mods.eln.client.render.VoxelModel.LOADER);
                e.register(mods.eln.client.render.StoreModel.ID, mods.eln.client.render.StoreModel.LOADER);   // barrel, storage tank
            });
        // flashlights: the "on" icon (item model override on eln:lit)
        modBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, e -> e.enqueueWork(mods.eln.client.render.LitProperty::register));
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent.class,
            e -> e.registerAboveAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eln", "tutorial_sign"),
                mods.eln.sixnode.tutorialsign.TutorialSignHud::render));
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class,
            e -> e.registerLayerDefinition(mods.eln.client.entity.ReplicatorModel.LAYER, mods.eln.client.entity.ReplicatorModel::createLayer));
        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, FrameTime::onFrame);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderHighlightEvent.Block.class, mods.eln.client.render.ChiselOutline::onHighlight);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderHighlightEvent.Block.class, mods.eln.client.render.KitOutline::onHighlight);
        ClientScreens.registerAll();
        mods.eln.gui.ElnNodeMenu.clientLayout = mods.eln.client.gui.ElnLayouts::apply;
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent.class, ClientKeys::register);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class, ClientKeys::tick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ScreenEvent.KeyPressed.Post.class, ClientKeys::screenKey);
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent.class,
            e -> {
                e.register(ElnRegistry.NODE_MENU.get(), mods.eln.client.gui.ElnScreens::create);
                e.register(ElnRegistry.XRAY_MENU.get(), mods.eln.client.gui.XRayScannerScreen::new);
            });
        XRayScan.install();
        VisualCheck.install();   // dev only: -Deln.visualCheck
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent.class, ItemTooltips::onTooltip);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class, e -> XRayScan.tick());
        // the optional schematic icon set (Options -> Resource Packs): overrides textures/item/<id>.png
        modBus.addListener(net.neoforged.neoforge.event.AddPackFindersEvent.class,
            e -> e.addPackFinders(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Eln.MODID, "resourcepacks/schematic_icons"),
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                net.minecraft.network.chat.Component.literal("Electrical Age: schematic icons"),
                net.minecraft.server.packs.repository.PackSource.BUILT_IN, false,
                net.minecraft.server.packs.repository.Pack.Position.TOP));
    }

    /** A fluid's still and flowing textures, tinted. */
    static net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions fluid(String stillNs, String still, String flowNs, String flow, int tint) {
        var stillId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(stillNs, still);
        var flowId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(flowNs, flow);
        return new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public net.minecraft.resources.ResourceLocation getStillTexture() {
                return stillId;
            }

            @Override
            public net.minecraft.resources.ResourceLocation getFlowingTexture() {
                return flowId;
            }

            @Override
            public int getTintColor() {
                return tint;
            }
        };
    }

    static final class ClientHooks implements UtilsClient.Hooks {
        @Override
        public float distanceFromClientPlayer(double x, double y, double z) {
            var p = Minecraft.getInstance().player;
            if (p == null) return 0;
            return (float) (Math.abs(x - p.getX()) + Math.abs(y - p.getY()) + Math.abs(z - p.getZ()));
        }

        @Override
        public int getLight(Level w, int x, int y, int z) {
            if (w == null) return 15;
            BlockPos pos = new BlockPos(x, y, z);
            return Math.max(w.getBrightness(LightLayer.BLOCK, pos), w.getBrightness(LightLayer.SKY, pos) - w.getSkyDarken());
        }

        @Override
        public float playerYaw() {
            var p = Minecraft.getInstance().player;
            return p == null ? 0 : p.getYRot();
        }

        @Override
        public float playerPitch() {
            var p = Minecraft.getInstance().player;
            return p == null ? 0 : p.getXRot();
        }

        @Override
        public double playerX() {
            var p = Minecraft.getInstance().player;
            return p == null ? 0 : p.getX();
        }

        @Override
        public double playerZ() {
            var p = Minecraft.getInstance().player;
            return p == null ? 0 : p.getZ();
        }

        @Override
        public net.minecraft.world.item.ItemStack playerHelmet() {
            var p = Minecraft.getInstance().player;
            return p == null ? net.minecraft.world.item.ItemStack.EMPTY : p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        }

        @Override
        public boolean isGameInPause() {
            return Minecraft.getInstance().isPaused();
        }

        @Override
        public void drawEntityItem(ItemEntity entityItem, double x, double y, double z, float roty, float scale) {
            // R4: items shown on machines (submitItem at the current GL11 matrix)
        }
    }
}
