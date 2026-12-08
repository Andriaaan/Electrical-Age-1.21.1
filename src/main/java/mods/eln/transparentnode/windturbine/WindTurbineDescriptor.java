package mods.eln.transparentnode.windturbine;

import mods.eln.wiki.Guide;
import mods.eln.misc.UtilsClient;

import mods.eln.gl.GL11;

import mods.eln.ghost.GhostGroup;
import mods.eln.misc.*;
import mods.eln.misc.Obj3D.Obj3DPart;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class WindTurbineDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    private final Obj3D obj;
    private final Obj3DPart main;
    private final Obj3DPart rot;
    private final Obj3DPart halo;

    public final ElectricalCableDescriptor cable;

    final double nominalPower;
    final double maxVoltage;
    private final double maxWind;
    final int offY;
    final int rayX;
    final int rayY;
    final int rayZ;
    int blockMalusSubCount;
    final double blockMalus;
    final String soundName;
    final float nominalVolume;
    final FunctionTable PfW;
    double speed;

    public WindTurbineDescriptor(String name, Obj3D obj, ElectricalCableDescriptor cable, FunctionTable PfW,
                                 double nominalPower, double nominalWind, double maxVoltage, double maxWind, int offY,
                                 int rayX, int rayY, int rayZ, int blockMalusMinCount, double blockMalus,
                                 String soundName, float nominalVolume) {
        super(name, WindTurbineElement.class, null);

        this.cable = cable;
        this.nominalPower = nominalPower;
        this.maxVoltage = maxVoltage;
        this.maxWind = maxWind;
        this.offY = offY;
        this.rayX = rayX;
        this.rayY = rayY;
        this.rayZ = rayZ;
        this.blockMalusSubCount = blockMalusMinCount + 1;
        this.blockMalus = blockMalus;
        this.soundName = soundName;
        this.nominalVolume = nominalVolume;
        this.PfW = PfW.duplicate(nominalWind, nominalPower);
        this.obj = obj;
        if (obj != null) {
            main = obj.getPart("main");
            rot = obj.getPart("rot");
            halo = obj.getPart("halo");
            if (rot != null) {
                speed = rot.getFloat("speed");
            }
        } else {
            main = null;
            rot = null;
            halo = null;
        }

        voltageLevelColor = VoltageLevelColor.LowVoltage;
    }

    public void setParent(net.minecraft.world.item.Item item, int damage) {
        super.setParent(item, damage);
        Data.addEnergy(newItemStack());
    }

    public void setGhostGroup(GhostGroup ghostGroup) {
        blockMalusSubCount += ghostGroup.size();
        this.ghostGroup = ghostGroup;
    }

    public void draw(float alpha, boolean haloState) {
        if (main != null) main.draw();
        if (rot != null) rot.draw(alpha, 1f, 0f, 0f);
        if (halo != null) {
            if (haloState) {
                UtilsClient.disableLight();
                UtilsClient.enableBlend();
                UtilsClient.disableCulling();
                GL11.glColor3f(1.f, 0.f, 0.f);
                halo.draw();
                UtilsClient.enableCulling();
                UtilsClient.disableBlend();
                UtilsClient.enableLight();
            }
        }
    }

    @Override
    public Direction getFrontFromPlace(Direction side,
                                       LivingEntity entityLiving) {
        return Direction.XN;
    }

    // 26.x port: handleRenderType() removed (client rendering; redone in P3)

    // 26.x port: shouldUseRenderHelper() removed (client rendering; redone in P3)

    @Override
    public boolean hasItemDraw() {
        return true;
    }

    @Override
    public void drawItem(boolean entity) {
        objItemScale(obj);
        Direction.ZN.glRotateXnRef();
        draw(0f, false);

    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer,
                               List<String> list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);

        list.add(tr("Generates energy from wind."));
        list.add(tr("Voltage: %1$V", Utils.plotValue(maxVoltage)));
        list.add(tr("Power: %1$W", Utils.plotValue(nominalPower)));
        list.add(tr("Wind area:"));
        list.add("  " + tr("Front: %1$", rayX));
        list.add("  " + tr("Up/Down: %1$", rayY));
        list.add("  " + tr("Left/Right: %1$", rayZ));
    }

    /** The mini-guide: ratings, the free air it needs, its terminal. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .row(tr("Highest voltage"), Utils.plotVolt(maxVoltage))
            .power(nominalPower)
            .row(tr("Free air it needs"), tr("%1$ blocks in front, %2$ up and down, %3$ to each side", rayX, rayY, rayZ))
            .row(tr("Loss per block in the way"), String.format("%.0f%%", blockMalus * 100))
            .connection()
            .text(tr("One terminal, low on a side; hit it with a wrench to move it to the next side. It grounds itself."))
            .text(tr("Use %1$ cable and charge a battery with it.", Utils.plotVolt(maxVoltage).trim()))
            .works()
            .text(tr("The wind grows with height up to y 100 (none below y 0); rain and storms add to it."))
            .text(tr("It works day and night, but the wind comes and goes: keep a battery on it."));
    }
}
