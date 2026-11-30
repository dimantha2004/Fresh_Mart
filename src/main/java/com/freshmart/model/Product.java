package com.freshmart.model;

import com.freshmart.exception.InsufficientStockException;
import com.freshmart.exception.ValidationException;
import com.freshmart.repository.Identifiable;
import com.freshmart.util.Money;
import com.freshmart.util.Validator;

import java.io.Serializable;
import java.math.BigDecimal;

public class Product implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String productId;
    private String name;
    private Category category;
    private BigDecimal unitPrice;
    private int stockQuantity;
    /** null means the status follows the quantity */
    private StockStatus statusOverride;
    private String imagePath;

    public Product(String productId, String name, Category category, BigDecimal unitPrice, int stockQuantity) {
        this.productId = Validator.requireText(productId, "Product ID").toUpperCase();
        setName(name);
        setCategory(category);
        setUnitPrice(unitPrice);
        setStockQuantity(stockQuantity);
    }

    public StockStatus getStockStatus() {
        if (stockQuantity == 0) return StockStatus.OUT_OF_STOCK;
        return statusOverride != null ? statusOverride : StockStatus.forQuantity(stockQuantity);
    }

    public StockStatus getStatusOverride() { return statusOverride; }

    public String getImagePath() { return imagePath; }

    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    /** A manual status lasts until the quantity changes. */
    public void setStockStatus(StockStatus status) {
        if (status == null) throw new ValidationException("Stock status is required.");
        if (stockQuantity == 0 && status != StockStatus.OUT_OF_STOCK) {
            throw new ValidationException("A product with no units can only be Out of Stock.");
        }
        statusOverride = status == StockStatus.forQuantity(stockQuantity) ? null : status;
    }

    public void reduceStock(int quantity) {
        if (quantity <= 0) throw new ValidationException("Quantity must be at least 1.");
        if (quantity > stockQuantity) throw new InsufficientStockException(name, quantity, stockQuantity);
        stockQuantity -= quantity;
        statusOverride = null;
    }

    public void restoreStock(int quantity) {
        if (quantity <= 0) throw new ValidationException("Quantity must be at least 1.");
        stockQuantity += quantity;
    }

    @Override
    public String getId() { return productId; }

    public String getProductId() { return productId; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getStockQuantity() { return stockQuantity; }

    public void setName(String name) { this.name = Validator.requireText(name, "Product name"); }

    public void setCategory(Category category) {
        if (category == null) throw new ValidationException("Category is required.");
        this.category = category;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        if (unitPrice == null || Money.round(unitPrice).signum() <= 0) {
            throw new ValidationException("Unit price must be greater than zero.");
        }
        this.unitPrice = Money.round(unitPrice);
    }

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) throw new ValidationException("Stock quantity cannot be negative.");
        if (this.stockQuantity != stockQuantity) statusOverride = null;
        this.stockQuantity = stockQuantity;
    }

    @Override
    public String toString() { return productId + " - " + name; }
}
