package mods.eln.metallurgy;

import mods.eln.Eln;
import mods.eln.misc.Obj3D;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.wiki.Guide;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static mods.eln.i18n.I18N.tr;

/**
 * The coke oven's door: the controller of a 3x3x3 shell of refractory bricks (BrickShell.cokeOven). Coal in, coke out;
 * it burns the coal's own gas, so it needs no fuel or power. Model: tools/models/metallurgy.py (cokeoven).
 */
public class CokeOvenDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    /** Seconds to bake one coal into coke. */
    public static final double SECONDS_PER_COKE = 30;
    final Obj3D obj;

    public CokeOvenDescriptor(String name, String model) {
        super(name, CokeOvenElement.class, CokeOvenRender.class);
        obj = Eln.obj.getObj(model);
    }

    void draw() {
        if (obj != null) {
            var p = obj.getPart("main");
            if (p != null) p.draw();
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, net.minecraft.world.entity.player.Player player, List list, boolean adv) {
        super.addInformation(stack, player, list, adv);
        list.add(tr("The door of a 3x3x3 refractory brick oven"));
        list.add(tr("Coal in, coke out: %1$ s each, no fuel", String.format("%.0f", SECONDS_PER_COKE)));
    }

    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .row(tr("Coke"), tr("1 per coal, %1$ s each", String.format("%.0f", SECONDS_PER_COKE)))
            .row(tr("Fuel"), tr("none: it burns the coal's own gas"))
            .row(tr("Shell"), tr("26 refractory bricks blocks, hollow middle"))
            .connection()
            .text(tr("Build a 3x3x3 cube of refractory bricks with an empty block in the middle, and put the oven door in the middle of one face, facing out."))
            .text(tr("Hoppers and pipes: coal goes into the input, coke comes out of the output."))
            .works()
            .text(tr("While the shell is whole it bakes one coal at a time into coke. A broken shell stops it; the GUI and Jade say how many blocks are wrong."))
            .text(tr("Coke burns twice as long as coal and is the blast furnace's fuel."));
    }
}
