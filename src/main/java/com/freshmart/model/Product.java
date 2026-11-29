package com.freshmart.model;

import com.freshmart.exception.InsufficientStockException;
import com.freshmart.exception.ValidationException;
import com.freshmart.repository.Identifiable;
import com.freshmart.util.Money;
import com.freshmart.util.Validator;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * A product in the FreshMart catalogue. The stock status is not stored: it is calculated from
 * the stock quantity every time it is read, so it is always consistent with the real stock.
 */
public class Product implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String productId;
    private String name;
    private Category category;
    private BigDecimal unitPrice;
    private int stockQuantity;
    /** A status set by the administrator, or null to follow the quantity. */
    private StockStatus statusOverride;
    /** Where the uploaded picture is, for example product-images/V001.jpg, or null if there is none. */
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

    /**
     * Sets the status by hand, for example to withdraw damaged stock from sale. It stays until the
     * quantity next changes through an edit or an order. A product with no units is always Out of Stock.
     */
    public void setStockStatus(StockStatus status) {
        if (status == null) throw new ValidationException("Stock status is required.");
        if (stockQuantity == 0 && status != StockStatus.OUT_OF_STOCK) {
            throw new ValidationException("A product with no units can only be Out of Stock.");
        }
        statusOverride = status == StockStatus.forQuantity(stockQuantity) ? null : status;
    }

    /** Removes units when an order is placed. Fails without changing anything if stock is short. */
    public void reduceStock(int quantity) {
        if (quantity <= 0) throw new ValidationException("Quantity must be at least 1.");
        if (quantity > stockQuantity) throw new InsufficientStockException(name, quantity, stockQuantity);
        stockQuantity -= quantity;
        statusOverride = null;
    }

    /** Puts units back when an eligible order is cancelled. */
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
