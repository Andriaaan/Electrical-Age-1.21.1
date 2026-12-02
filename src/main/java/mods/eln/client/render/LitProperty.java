package mods.eln.client.render;

import mods.eln.generic.ElnItem;
import mods.eln.item.electricalitem.ElectricalLampItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

/** R5: item property `eln:lit` (1 when on): a flashlight that is on (1.12 ElectricalLampItem drew its "on" icon). */
public final class LitProperty {
    private LitProperty() {
    }

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("eln", "lit");

    /** On every flashlight item (client setup). */
    public static void register() {
        for (var h : mods.eln.registry.ElnRegistry.ALL_ITEMS)
            if (h.get() instanceof ElnItem i && i.descriptor instanceof ElectricalLampItem)
                ItemProperties.register(h.get(), ID, (stack, level, owner, seed) ->
                    stack.getItem() instanceof ElnItem e && e.descriptor instanceof ElectricalLampItem lamp && lamp.isLit(stack) ? 1f : 0f);
    }
}
