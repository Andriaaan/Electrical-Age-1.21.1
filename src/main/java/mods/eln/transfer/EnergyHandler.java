package mods.eln.transfer;

/** Forge Energy storage, transactional (backport of the later NeoForge EnergyHandler). */
public interface EnergyHandler {
    long getAmountAsLong();

    long getCapacityAsLong();

    int insert(int amount, TransactionContext transaction);

    int extract(int amount, TransactionContext transaction);
}
