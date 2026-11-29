package com.freshmart.model;

/** Stock status normally follows the quantity; an administrator may also set it (see Product). */
public enum StockStatus {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock");

    /** Assumption: 10 units or fewer (but more than zero) counts as Low Stock. */
    public static final int LOW_STOCK_THRESHOLD = 10;

    private final String displayName;

    StockStatus(String displayName) { this.displayName = displayName; }

    public static StockStatus forQuantity(int quantity) {
        if (quantity <= 0) return OUT_OF_STOCK;
        if (quantity <= LOW_STOCK_THRESHOLD) return LOW_STOCK;
        return IN_STOCK;
    }

    /** The brief allows an order only when every selected product is In Stock. */
    public boolean isOrderable() { return this == IN_STOCK; }

    @Override
    public String toString() { return displayName; }
}
