package com.freshmart.algorithm;

import com.freshmart.model.Product;

import java.util.Comparator;

public enum ProductSortOption {
    ID("Product ID", Comparator.comparing(Product::getProductId)),
    NAME("Name (A-Z)", Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER)),
    PRICE_LOW_HIGH("Price (low to high)", Comparator.comparing(Product::getUnitPrice)),
    PRICE_HIGH_LOW("Price (high to low)", Comparator.comparing(Product::getUnitPrice).reversed()),
    STOCK_LOW_HIGH("Stock (low to high)", Comparator.comparingInt(Product::getStockQuantity));

    private final String label;
    private final Comparator<Product> comparator;

    ProductSortOption(String label, Comparator<Product> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public Comparator<Product> comparator() { return comparator; }

    @Override
    public String toString() { return label; }
}
