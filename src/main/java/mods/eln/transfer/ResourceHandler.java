package mods.eln.transfer;

/** Indexed storage of resources, transactional (backport of the later NeoForge ResourceHandler). */
public interface ResourceHandler<T extends Resource> {
    int size();

    T getResource(int index);

    long getAmountAsLong(int index);

    long getCapacityAsLong(int index, T resource);

    boolean isValid(int index, T resource);

    int insert(int index, T resource, int amount, TransactionContext transaction);

    int extract(int index, T resource, int amount, TransactionContext transaction);

    default int getAmountAsInt(int index) {
        return (int) Math.min(Integer.MAX_VALUE, getAmountAsLong(index));
    }

    /** Insert into any index, in order. */
    default int insert(T resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0) return 0;
        int done = 0;
        for (int i = 0; i < size() && done < amount; i++) done += insert(i, resource, amount - done, transaction);
        return done;
    }

    /** Extract from any index, in order. */
    default int extract(T resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0) return 0;
        int done = 0;
        for (int i = 0; i < size() && done < amount; i++) done += extract(i, resource, amount - done, transaction);
        return done;
    }
}
