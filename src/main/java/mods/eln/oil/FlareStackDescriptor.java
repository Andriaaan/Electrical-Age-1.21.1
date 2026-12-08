package mods.eln.oil;

import mods.eln.wiki.Guide;
import static mods.eln.i18n.I18N.tr;
import mods.eln.Eln;
import mods.eln.misc.Obj3D;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 26.x (Baughn, Q4): the flare stack burns whatever is piped (or poured) into it, for nothing: the sink that keeps a
 * column from backing up. The flame and smoke depend on the fluid: gas burns clean, heavy oil and residue smoke
 * black, steam and water just vent. Placeholder model.
 */
public class FlareStackDescriptor extends TransparentNodeDescriptor implements mods.eln.wiki.WikiInfo {
    public static final int TANK_MB = 4000;
    /** mB/s it burns at most. */
    public static final double BURN_RATE = 250;
    final Obj3D obj;

    public FlareStackDescriptor(String name, String model) {
        super(name, FlareStackElement.class, FlareStackRender.class);
        obj = Eln.obj.getObj(model);
    }

    void draw() {
        if (obj != null) for (var p : obj.parts()) p.draw();
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, net.minecraft.world.entity.player.Player player, List list, boolean adv) {
        super.addInformation(stack, player, list, adv);
        list.add(mods.eln.i18n.I18N.tr("Burns any fluid piped in, up to %1$ mB/s, for nothing", String.format("%.0f", BURN_RATE)));
    }

    /** The mini-guide: what it burns and how fast. */
    @Override
    public void wikiLines(List<String> lines) {
        new Guide(lines).data()
            .row(tr("Burns"), Guide.mbs(BURN_RATE))
            .row(tr("Tank"), Guide.mb(TANK_MB))
            .connection()
            .text(tr("Fluid: by fuel pipe or iron pipe, or poured in from a bucket. No power needed."))
            .works()
            .text(tr("It burns whatever it gets, for nothing: put it on a column cut you do not use so the column does not back up."));
    }
}
