package com.freshmart.model;

import com.freshmart.exception.InsufficientStockException;
import com.freshmart.exception.ValidationException;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The customer's cart for the current session. A LinkedHashMap keyed by product ID gives O(1)
 * lookups when the same product is added twice, while keeping the order products were added in.
 * Stock is checked here for quick feedback, and checked again by OrderService when ordering.
 */
public class ShoppingCart {
    private final Map<String, Line> lines = new LinkedHashMap<>();

    public void add(Product product, int quantity) {
        Line existing = lines.get(product.getProductId());
        setQuantity(product, (existing == null ? 0 : existing.quantity()) + quantity);
    }

    public void setQuantity(Product product, int quantity) {
        if (!product.getStockStatus().isOrderable()) {
            throw new ValidationException(product.getName() + " is " + product.getStockStatus()
                    + ". Only In Stock products can be ordered.");
        }
        if (quantity <= 0) throw new ValidationException("Quantity must be at least 1.");
        if (quantity > product.getStockQuantity()) {
            throw new InsufficientStockException(product.getName(), quantity, product.getStockQuantity());
        }
        lines.put(product.getProductId(), new Line(product, quantity));
    }

    public void remove(String productId) { lines.remove(productId); }

    public void clear() { lines.clear(); }

    public boolean isEmpty() { return lines.isEmpty(); }

    public Collection<Line> getLines() { return Collections.unmodifiableCollection(lines.values()); }

    /** Product ID -> quantity, the form OrderService needs to place the order. */
    public Map<String, Integer> toQuantities() {
        Map<String, Integer> result = new LinkedHashMap<>();
        lines.forEach((id, line) -> result.put(id, line.quantity()));
        return result;
    }

    public int getItemCount() {
        return lines.values().stream().mapToInt(Line::quantity).sum();
    }

    public record Line(Product product, int quantity) { }
}
