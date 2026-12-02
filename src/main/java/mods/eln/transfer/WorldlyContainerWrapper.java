package mods.eln.transfer;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;

public class WorldlyContainerWrapper extends ContainerWrapper {
    public WorldlyContainerWrapper(WorldlyContainer container, Direction side) {
        super(container, side);
    }
}
