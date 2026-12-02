package mods.eln.transfer;

/** A transaction that handlers can journal their changes in (the later NeoForge transfer API, backported). */
public interface TransactionContext {
    /** 0 for a root transaction. */
    int depth();
}
