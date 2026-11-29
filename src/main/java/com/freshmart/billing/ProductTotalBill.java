package com.freshmart.billing;

import com.freshmart.model.Category;
import com.freshmart.model.OrderItem;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The concrete component, step 1: the product total, which is the sum of unit price x quantity. */
public class ProductTotalBill implements BillComponent {
    private final Map<Category, BigDecimal> subtotals = new EnumMap<>(Category.class);
    private BigDecimal total = BigDecimal.ZERO;

    public ProductTotalBill(List<OrderItem> items) {
        for (OrderItem item : items) {
            total = total.add(item.subtotal());
            subtotals.merge(item.category(), item.subtotal(), BigDecimal::add);
        }
    }

    @Override
    public BigDecimal amount() { return total; }

    @Override
    public Map<Category, BigDecimal> categorySubtotals() { return Collections.unmodifiableMap(subtotals); }
}
