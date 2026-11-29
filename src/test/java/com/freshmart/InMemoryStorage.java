package com.freshmart;

import com.freshmart.repository.DataStorage;
import com.freshmart.repository.DataStore;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;

/** Test storage: keeps a serialised copy, so rule tests run quickly without a database server. */
public class InMemoryStorage implements DataStorage {
    private byte[] saved;
    /** Set to make the next save fail, as when the database is unavailable. */
    public boolean failNextSave;

    @Override
    public DataStore load() {
        if (saved == null) return new DataStore();
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(saved))) {
            return (DataStore) in.readObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void save(DataStore data) {
        if (failNextSave) {
            failNextSave = false;
            throw new UncheckedIOException(new IOException("save failed"));
        }
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(data);
            }
            saved = bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
