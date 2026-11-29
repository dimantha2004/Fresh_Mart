package com.freshmart.repository;

/**
 * The application's data: loaded into memory at start and saved through a {@link DataStorage}.
 *
 * Services change objects in memory and then call {@link #commit()}. If saving fails, memory is
 * reloaded from storage, so an order and its stock changes are either both saved or both undone.
 */
public class Database {
    private final DataStorage storage;
    private DataStore data;

    public Database(DataStorage storage) {
        this.storage = storage;
        this.data = storage.load();
    }

    public DataStore data() {
        if (data == null) data = storage.load(); // an earlier failed save could not reload at once
        return data;
    }

    public boolean isEmpty() { return data().products().count() == 0 && data().administrators().count() == 0; }

    public void commit() {
        try {
            storage.save(data());
        } catch (RuntimeException failure) {
            rollback(failure);
            throw failure;
        }
    }

    /** Discards unsaved changes after a failure by reloading what was last saved. */
    public void rollback(RuntimeException failure) {
        data = null;
        try {
            data = storage.load();
        } catch (RuntimeException stillDown) {
            failure.addSuppressed(stillDown);
        }
    }
}
