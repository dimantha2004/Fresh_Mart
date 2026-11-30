package com.freshmart.model;

public enum Category {
    VEGETABLES("Vegetables"),
    FRUITS("Fruits"),
    DAIRY("Dairy"),
    HOUSEHOLD_ESSENTIALS("Household Essentials");

    private final String displayName;

    Category(String displayName) { this.displayName = displayName; }

    @Override
    public String toString() { return displayName; }
}
