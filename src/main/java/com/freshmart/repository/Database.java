package com.freshmart.repository;

public class Database {
    private final DataStorage storage;
    private DataStore data;

    public Database(DataStorage storage) {
        this.storage = storage;
        this.data = storage.load();
    }

    public DataStore data() {
        if (data == null) data = storage.load();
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

    /** Reloads saved data after a failed save. */
    public void rollback(RuntimeException failure) {
        data = null;
        try {
            data = storage.load();
        } catch (RuntimeException stillDown) {
            failure.addSuppressed(stillDown);
        }
    }
}
