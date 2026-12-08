package mods.eln.client;

import com.mojang.blaze3d.platform.InputConstants;
import mods.eln.Eln;
import mods.eln.network.ElnNet;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * EA's keys (1.12 ClientKeyHandler): the wiki key (X) opens WikiScreen, at the hovered item's page in an inventory;
 * the wrench key (C), held while clicking a switch to open its screen. With a chisel
 * in the main hand it opens the chisel's brush menu instead (ChiselRadial), and the server is not told the key is down.
 */
final class ClientKeys {
    private ClientKeys() {
    }

    static final String CATEGORY = "key.categories.eln";
    static final KeyMapping WRENCH = new KeyMapping("key.eln.wrench", InputConstants.KEY_C, CATEGORY);
    static final KeyMapping WIKI = new KeyMapping("key.eln.wiki", InputConstants.KEY_X, CATEGORY);
    static boolean wrenchDown;

    static void register(RegisterKeyMappingsEvent e) {
        e.register(WIKI);
        e.register(WRENCH);
    }

    /** The wiki key over a stack in an inventory screen (one that did not use the key itself): that item's page. */
    static void screenKey(net.neoforged.neoforge.client.event.ScreenEvent.KeyPressed.Post e) {
        if (!WIKI.matches(e.getKeyCode(), e.getScanCode())) return;
        if (!(e.getScreen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s)) return;
        var slot = s.getSlotUnderMouse();
        if (slot == null || !slot.hasItem()) return;
        Minecraft.getInstance().setScreen(new WikiScreen(s, slot.getItem()));
        e.setCanceled(true);
    }

    static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return;
        while (WIKI.consumeClick()) {
            if (mc.screen == null && mc.player != null) mc.setScreen(new WikiScreen(null, null));
        }
        boolean clicked = false;
        while (WRENCH.consumeClick()) clicked = true;
        boolean down = WRENCH.isDown();
        if ((down || clicked) && !wrenchDown && mc.screen == null && mc.player != null
            && mc.player.getMainHandItem().getItem() instanceof mods.eln.node.voxel.ChiselItem) {
            // (a tap shorter than a tick leaves only the click: the menu then stays open until a choice or Esc)
            mc.setScreen(ChiselRadial.create(mc.player.getMainHandItem(), WRENCH, down));
            return;
        }
        if (down == wrenchDown) return;
        wrenchDown = down;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            out.writeByte(Eln.packetPlayerKey);
            out.writeByte(mods.eln.server.PlayerKeys.WRENCH);
            out.writeBoolean(down);
            ElnNet.sendToServer(bos);
        } catch (IOException ignored) {
        }
    }
}
