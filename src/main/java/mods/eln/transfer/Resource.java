package mods.eln.transfer;

/** An immutable kind of thing a handler holds (an item or fluid with its components), without an amount. */
public interface Resource {
    boolean isEmpty();
}
