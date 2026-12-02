package mods.eln.transfer;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Backport of the later NeoForge transaction: journals ({@link SnapshotJournal}) record their state the first time
 * they change in a transaction; closing without {@link #commit()} reverts them, committing a nested transaction hands
 * the snapshots to its parent, committing the root fires {@link SnapshotJournal#onRootCommit}. Server-thread only, as
 * the device code using it.
 */
public final class Transaction implements TransactionContext, AutoCloseable {
    private static final ThreadLocal<List<Transaction>> STACK = ThreadLocal.withInitial(ArrayList::new);

    private final Transaction parent;
    private final int depth;
    private final Map<SnapshotJournal<?>, Object> snapshots = new IdentityHashMap<>();
    private final List<Runnable> onRootCommit = new ArrayList<>();
    private boolean open = true;

    private Transaction(Transaction parent) {
        this.parent = parent;
        this.depth = parent == null ? 0 : parent.depth + 1;
    }

    /** A new outermost transaction; if one is already open on this thread, a nested one inside the innermost. */
    public static Transaction openRoot() {
        List<Transaction> stack = STACK.get();
        Transaction t = new Transaction(stack.isEmpty() ? null : stack.get(stack.size() - 1));
        stack.add(t);
        return t;
    }

    /** A transaction nested in the given one (or a root one for null). */
    public static Transaction openNested(TransactionContext parent) {
        List<Transaction> stack = STACK.get();
        Transaction p = parent instanceof Transaction t ? t : (stack.isEmpty() ? null : stack.get(stack.size() - 1));
        Transaction t = new Transaction(p);
        stack.add(t);
        return t;
    }

    @Override
    public int depth() {
        return depth;
    }

    boolean hasSnapshot(SnapshotJournal<?> j) {
        return snapshots.containsKey(j);
    }

    void putSnapshot(SnapshotJournal<?> j, Object snapshot) {
        snapshots.put(j, snapshot);
    }

    /** Runs the action when the outermost transaction commits (dropped on abort). */
    public void addRootCommitAction(Runnable r) {
        onRootCommit.add(r);
    }

    public void commit() {
        if (!open) throw new IllegalStateException("transaction already closed");
        open = false;
        pop();
        if (parent != null) {
            for (Map.Entry<SnapshotJournal<?>, Object> e : snapshots.entrySet())
                if (!parent.hasSnapshot(e.getKey())) parent.putSnapshot(e.getKey(), e.getValue());
            parent.onRootCommit.addAll(onRootCommit);
        } else {
            for (Map.Entry<SnapshotJournal<?>, Object> e : snapshots.entrySet()) e.getKey().rootCommitted(e.getValue());
            for (Runnable r : onRootCommit) r.run();
        }
    }

    @Override
    public void close() {
        if (!open) return;
        open = false;
        pop();
        for (Map.Entry<SnapshotJournal<?>, Object> e : snapshots.entrySet()) e.getKey().revert(e.getValue());
    }

    private void pop() {
        List<Transaction> stack = STACK.get();
        stack.remove(this);
    }
}
