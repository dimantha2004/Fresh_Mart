package com.freshmart.repository;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A generic in-memory collection of entities keyed by ID. A LinkedHashMap gives O(1) lookup,
 * insert and delete by ID while remembering insertion order (e.g. orders stay chronological).
 * Callers get copies of the contents, never the map itself, so they cannot bypass the services.
 */
public class Repository<T extends Identifiable> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, T> items = new LinkedHashMap<>();

    public Optional<T> findById(String id) {
        return Optional.ofNullable(id == null ? null : items.get(id));
    }

    public boolean exists(String id) { return items.containsKey(id); }

    public List<T> findAll() { return new ArrayList<>(items.values()); }

    public void save(T item) { items.put(item.getId(), item); }

    public boolean remove(String id) { return items.remove(id) != null; }

    public int count() { return items.size(); }
}
