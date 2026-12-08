package mods.eln.sixnode.wirelesssignal.rx;

import mods.eln.wiki.Guide;
import static mods.eln.i18n.I18N.tr;
import java.util.List;
import mods.eln.gl.GL11;

import mods.eln.misc.UtilsClient;

import mods.eln.misc.*;
import mods.eln.misc.Obj3D.Obj3DPart;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class WirelessSignalRxDescriptor extends SixNodeDescriptor implements mods.eln.wiki.WikiInfo {

    private Obj3D obj;
    Obj3DPart main, led;

    public WirelessSignalRxDescriptor(String name, Obj3D obj) {
        super(name, WirelessSignalRxElement.class, null);

        this.obj = obj;
        if (obj != null) {
            main = obj.getPart("main");
            led = obj.getPart("led");
        }

        voltageLevelColor = VoltageLevelColor.SignalVoltage;
    }

    @Override
    public void setParent(Item item, int damage) {
        super.setParent(item, damage);
        Data.addSignal(newItemStack());
    }

    // 26.x port: shouldUseRenderHelper() removed (client rendering; redone in P3)

    // 26.x port: handleRenderType() removed (client rendering; redone in P3)

    // 26.x port: shouldUseRenderHelperEln() removed (client rendering; redone in P3)

    @Override
    public boolean hasItemDraw() {
        return true;
    }

    @Override
    public void drawItem(boolean entity) {
        if (entity) {
            GL11.glScalef(2.8f, 2.8f, 2.8f);
        }
        draw(false);

    }

    public void draw(boolean connection) {
        if (main != null) main.draw();

        if (led != null) {
            UtilsClient.ledOnOffColor(connection);
            UtilsClient.drawLight(led);
        }
    }

    @Override
    public LRDU getFrontFromPlace(Direction side, Player player) {
        return super.getFrontFromPlace(side, player).inverse();
    }

    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .signal()
            .connection()
            .sides()
            .row(tr("Signal output"), Guide.near())
            .works()
            .text(tr("Outputs the signal of the transmitters on its channel; with several, its window chooses how they combine (largest, smallest or toggle)."));
    }
}
