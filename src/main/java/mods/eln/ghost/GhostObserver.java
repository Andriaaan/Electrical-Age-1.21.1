package mods.eln.ghost;

import mods.eln.misc.Coordonate;
import mods.eln.misc.Direction;
import net.minecraft.world.entity.player.Player;

public interface GhostObserver {

    public abstract Coordonate getGhostObserverCoordonate();

    public abstract void ghostDestroyed(int UUID);

    /** A player broke one of the ghost blocks; by default as any other loss of one. */
    default void ghostBrokenByPlayer(int UUID, net.minecraft.server.level.ServerPlayer player) {
        ghostDestroyed(UUID);
    }

    public abstract boolean ghostBlockActivated(int UUID, Player entityPlayer, Direction side, float vx, float vy, float vz);
}
