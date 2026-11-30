package com.freshmart.model;

import com.freshmart.exception.ValidationException;

import java.io.Serializable;
import java.math.BigDecimal;

/** Copies product details, so later changes do not affect past orders. */
public record OrderItem(String productId, String productName, Category category,
                        BigDecimal unitPrice, int quantity) implements Serializable {

    public OrderItem {
        if (quantity <= 0) throw new ValidationException("Quantity must be at least 1.");
    }

    public static OrderItem of(Product product, int quantity) {
        return new OrderItem(product.getProductId(), product.getName(), product.getCategory(),
                product.getUnitPrice(), quantity);
    }

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
