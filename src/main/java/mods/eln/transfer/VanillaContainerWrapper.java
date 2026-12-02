package mods.eln.transfer;

import net.minecraft.world.Container;

public final class VanillaContainerWrapper {
    private VanillaContainerWrapper() {
    }

    public static ResourceHandler<ItemResource> of(Container container) {
        return new ContainerWrapper(container);
    }
}
