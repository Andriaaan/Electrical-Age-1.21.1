package mods.eln.sixnode.electricalgatesource;

import mods.eln.wiki.Guide;
import mods.eln.gl.GL11;


import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.misc.VoltageLevelColor;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Collections;
import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class ElectricalGateSourceDescriptor extends SixNodeDescriptor implements mods.eln.wiki.WikiInfo {

    public boolean onOffOnly;

    public boolean autoReset = false;

    enum ObjType {Pot, Button}

    ObjType objType;
    float leverTx;
    ElectricalGateSourceRenderObj render;

    public ElectricalGateSourceDescriptor(String name, ElectricalGateSourceRenderObj render, boolean onOffOnly,
                                          String iconName) {
        super(name, ElectricalGateSourceElement.class, null, iconName);
        this.render = render;
        this.onOffOnly = onOffOnly;

        voltageLevelColor = VoltageLevelColor.SignalVoltage;
    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer, List list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);
        Collections.addAll(list, tr("Provides configurable signal\nvoltage.").split("\n"));
    }

    public void setWithAutoReset() {
        autoReset = true;
    }
    void draw(float factor, float distance, BlockEntity e) {
        render.draw(factor, distance, e);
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
        GL11.glScalef(1.5f, 1.5f, 1.5f);

        draw(0f, 1f, null);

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
            .text(onOffOnly ? tr("Right-click to switch the output between 0 and full signal.")
                : tr("Turn the knob (right-click, or its window) to set the output anywhere in the signal range."));
    }
}
