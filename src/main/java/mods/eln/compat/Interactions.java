package mods.eln.compat;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;

/** 1.21.1 useItemOn returns an ItemInteractionResult; the device code answers with InteractionResults. */
public final class Interactions {
    private Interactions() {
    }

    /** A handled click stops there; an unhandled one lets the held item act (not useWithoutItem, already tried). */
    public static ItemInteractionResult item(InteractionResult r) {
        return r.consumesAction() ? ItemInteractionResult.SUCCESS : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }
}
