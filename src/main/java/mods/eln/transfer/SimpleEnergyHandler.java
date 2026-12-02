package mods.eln.transfer;

/** A plain FE buffer. */
public class SimpleEnergyHandler extends SnapshotJournal<Integer> implements EnergyHandler {
    protected final int capacity, maxInsert, maxExtract;
    protected int energy;

    public SimpleEnergyHandler(int capacity) {
        this(capacity, capacity, capacity);
    }

    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract) {
        this.capacity = capacity;
        this.maxInsert = maxInsert;
        this.maxExtract = maxExtract;
    }

    @Override
    public long getAmountAsLong() {
        return energy;
    }

    @Override
    public long getCapacityAsLong() {
        return capacity;
    }

    public void set(int amount) {
        energy = Math.max(0, Math.min(capacity, amount));
    }

    @Override
    public int insert(int amount, TransactionContext tx) {
        int n = Math.max(0, Math.min(Math.min(amount, maxInsert), capacity - energy));
        if (n > 0) {
            updateSnapshots(tx);
            energy += n;
        }
        return n;
    }

    @Override
    public int extract(int amount, TransactionContext tx) {
        int n = Math.max(0, Math.min(Math.min(amount, maxExtract), energy));
        if (n > 0) {
            updateSnapshots(tx);
            energy -= n;
        }
        return n;
    }

    @Override
    protected Integer createSnapshot() {
        return energy;
    }

    @Override
    protected void revertToSnapshot(Integer snapshot) {
        energy = snapshot;
    }
}
