package com.freshmart.model;

import com.freshmart.exception.ValidationException;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * One line of an order. Product details are copied (snapshotted) at the moment the order is
 * placed, so later price or name changes in the catalogue do not alter past orders or invoices.
 */
public record OrderItem(String productId, String productName, Category category,
                        BigDecimal unitPrice, int quantity) implements Serializable {

    public OrderItem {
        if (quantity <= 0) throw new ValidationException("Quantity must be at least 1.");
    }

    public static OrderItem of(Product product, int quantity) {
        return new OrderItem(product.getProductId(), product.getName(), product.getCategory(),
                product.getUnitPrice(), quantity);
    }

    /** Unit price x quantity. */
    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
