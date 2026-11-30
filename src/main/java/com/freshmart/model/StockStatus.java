package com.freshmart.model;

public enum StockStatus {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock");

    public static final int LOW_STOCK_THRESHOLD = 10;

    private final String displayName;

    StockStatus(String displayName) { this.displayName = displayName; }

    public static StockStatus forQuantity(int quantity) {
        if (quantity <= 0) return OUT_OF_STOCK;
        if (quantity <= LOW_STOCK_THRESHOLD) return LOW_STOCK;
        return IN_STOCK;
    }

    /** Only In Stock products can be ordered. */
    public boolean isOrderable() { return this == IN_STOCK; }

    @Override
    public String toString() { return displayName; }
}
