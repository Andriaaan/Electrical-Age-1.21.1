package mods.eln.transfer;

public final class ResourceHandlerUtil {
    private ResourceHandlerUtil() {
    }

    /** Insert, filling indices that already hold the resource first, then the others. */
    public static <T extends Resource> int insertStacking(ResourceHandler<T> h, T resource, int amount, TransactionContext tx) {
        if (resource.isEmpty() || amount <= 0) return 0;
        int done = 0;
        for (int i = 0; i < h.size() && done < amount; i++)
            if (resource.equals(h.getResource(i))) done += h.insert(i, resource, amount - done, tx);
        for (int i = 0; i < h.size() && done < amount; i++)
            if (h.getResource(i).isEmpty()) done += h.insert(i, resource, amount - done, tx);
        return done;
    }
}
