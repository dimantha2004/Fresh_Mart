package com.freshmart.repository;

public interface DataStorage {

    DataStore load();

    void save(DataStore data);
}
