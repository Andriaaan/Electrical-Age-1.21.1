package mods.eln.transfer;

/** State that can be rolled back: call {@link #updateSnapshots} before changing it inside a transaction. */
public abstract class SnapshotJournal<T> {
    protected abstract T createSnapshot();

    protected abstract void revertToSnapshot(T snapshot);

    /** After the outermost transaction committed, with the state from before it. */
    protected void onRootCommit(T originalState) {
    }

    public void updateSnapshots(TransactionContext transaction) {
        if (transaction instanceof Transaction t && !t.hasSnapshot(this)) t.putSnapshot(this, createSnapshot());
    }

    @SuppressWarnings("unchecked")
    final void revert(Object snapshot) {
        revertToSnapshot((T) snapshot);
    }

    @SuppressWarnings("unchecked")
    final void rootCommitted(Object snapshot) {
        onRootCommit((T) snapshot);
    }
}
