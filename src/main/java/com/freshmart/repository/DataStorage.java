package com.freshmart.repository;

/** Where the application's data is kept between runs. */
public interface DataStorage {

    DataStore load();

    /** Saves everything, or nothing if any part fails. */
    void save(DataStore data);
}
