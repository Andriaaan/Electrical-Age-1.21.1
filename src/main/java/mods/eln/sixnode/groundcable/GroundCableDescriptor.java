package mods.eln.sixnode.groundcable;


import mods.eln.wiki.Guide;
import mods.eln.registry.ElnDeviceRegistry;
import mods.eln.Eln;
import mods.eln.misc.*;
import mods.eln.misc.Obj3D.Obj3DPart;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class GroundCableDescriptor extends SixNodeDescriptor implements mods.eln.wiki.WikiInfo {

    Obj3D obj;
    Obj3DPart main;

    public GroundCableDescriptor(String name, Obj3D obj) {
        super(name, GroundCableElement.class, null);
        this.obj = obj;
        if (obj != null) {
            main = obj.getPart("main");
        }
        voltageLevelColor = VoltageLevelColor.Neutral;
    }

    void draw() {
        if (main != null) main.draw();
    }

    @Override
    public void setParent(Item item, int damage) {
        super.setParent(item, damage);
        Data.addWiring(newItemStack());
    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer, List list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);
        list.add(tr("Provides a zero volt reference."));
        Collections.addAll(list, tr("Can be used to set a point of an\nelectrical network to 0V potential.\nFor example to ground negative battery contacts.").split("\n"));
        list.add(tr("Internal resistance: %1$\u2126", Utils.plotValue(ElnDeviceRegistry.getSmallRs())));
    }

    @Override
    public LRDU getFrontFromPlace(Direction side, Player player) {
        return super.getFrontFromPlace(side, player).left();
    }

    /** The mini-guide: what grounding does, where it goes. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .row(tr("Voltage"), Utils.plotVolt(0))
            .row(tr("Resistance"), Utils.plotOhm(ElnDeviceRegistry.getSmallRs()))
            .connection()
            .text(tr("Place it on a block face next to a battery's or a solar panel's minus, or join a cable to it."))
            .works()
            .text(tr("EA's lines are single wire: a lamp or machine returns its current through ground."))
            .text(tr("Ground a source's minus once; every load on its plus line then works."))
            .text(tr("Never ground a plus line: that is a short circuit."));
    }
}
