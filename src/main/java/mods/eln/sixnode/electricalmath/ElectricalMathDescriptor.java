package mods.eln.sixnode.electricalmath;

import mods.eln.misc.UtilsClient;

import mods.eln.gl.GL11;


import mods.eln.misc.Obj3D;
import mods.eln.misc.Obj3D.Obj3DPart;
import mods.eln.misc.Utils;
import mods.eln.misc.VoltageLevelColor;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;
import mods.eln.wiki.Guide;

import static mods.eln.i18n.I18N.tr;

public class ElectricalMathDescriptor extends SixNodeDescriptor implements mods.eln.wiki.WikiInfo {

    public float[] pinDistance;

    Obj3D obj;
    Obj3DPart main, door;
    Obj3DPart led[] = new Obj3DPart[8];

    float alphaOff;

    static final boolean[] ledDefault = {true, false, true, false, true, true, true, false};

    public ElectricalMathDescriptor(String name, Obj3D obj) {
        super(name, ElectricalMathElement.class, null);
        this.obj = obj;
        if (obj != null) {
            main = obj.getPart("main");
            door = obj.getPart("door");
            if (door != null) {
                alphaOff = door.getFloat("alphaOff");
            }
            for (int idx = 0; idx < 8; idx++) {
                led[idx] = obj.getPart("led" + idx);
            }

            pinDistance = Utils.getSixNodePinDistance(main);
        }

        voltageLevelColor = VoltageLevelColor.SignalVoltage;
    }

    @Override
    public void setParent(Item item, int damage) {
        super.setParent(item, damage);
        Data.addSignal(newItemStack());
    }
    void draw(float open, boolean ledOn[]) {
        if (main != null) main.draw();
        if (door != null) door.draw((1f - open) * alphaOff, 0f, 1f, 0f);

        for (int idx = 0; idx < 8; idx++) {
            if (ledOn[idx]) {
                if ((idx & 3) == 0)
                    GL11.glColor3f(0.8f, 0f, 0f);
                else
                    GL11.glColor3f(0f, 0.8f, 0f);
                UtilsClient.drawLight(led[idx]);
            } else {
                GL11.glColor3f(0.3f, 0.3f, 0.3f);
                led[idx].draw();
            }
        }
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
        GL11.glTranslatef(-0.3f, -0.1f, 0f);
        GL11.glRotatef(90, 1, 0, 0);
        draw(0.7f, ledDefault);

    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer, List list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);
        Collections.addAll(list, tr("Calculates an output signal from\n3 inputs (A, B, C) using an equation.").split("\n"));
    }

    // 26.x port: top() removed (client rendering; redone in P3)
    // 26.x port: bottom() removed (client rendering; redone in P3)

    /** The expression language, as the 1.12 wiki listed it. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .signal()
            .row(tr("Inputs"), "A, B, C")
            .connection()
            .sides()
            .row(tr("Signal output"), Guide.far())
            .text(tr("Inputs: B on the near side, A and C on the left and right (the letters on its face); unused inputs can be turned off in its window."))
            .works()
            .text(tr("Write an equation of A, B and C in its window; the output follows it. Complex equations need a redstone dust in its slot."));
        lines.add(Guide.HEAD + tr("Equations"));
        lines.add(tr("Applicable mathematical operators:"));
        lines.add("  + - * / > <");
        lines.add(tr("Applicable boolean operators:"));
        lines.add("  & | = ^");
        lines.add(tr("Applicable functions:"));
        // the functions Equation knows, with their argument counts
        for (String f : new String[]{"if(condition,then,else)", "min(x,y)", "max(x,y)", "sin(alpha)", "cos(alpha)", "asin(x)",
            "acos(x)", "abs(value)", "pow(x,y)", "ramp(period)", "rs(reset,set)", "rc(tau,value)", "integrate(value,resetTrigger)",
            "integrate(value,minOutput,maxOutput)", "derivate(value)", "batteryCharge(normalizedBatVoltage)",
            "pid(target,hit,p,i,d)", "pid(target,hit,p,i,d,minOut,maxOut)", "scale(x,inMin,inMax,outMin,outMax)"}) {
            lines.add("  " + f);
        }
    }
}
