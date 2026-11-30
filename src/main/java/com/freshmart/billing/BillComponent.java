package com.freshmart.billing;

import com.freshmart.model.Category;

import java.math.BigDecimal;
import java.util.Map;

/** Decorator pattern: component. */
public interface BillComponent {

    BigDecimal amount();

    Map<Category, BigDecimal> categorySubtotals();

    default BigDecimal discountFor(Category category) { return BigDecimal.ZERO; }

    default BigDecimal discountTotal() { return BigDecimal.ZERO; }

    default BigDecimal deliveryFee() { return BigDecimal.ZERO; }

    default BigDecimal taxFor(Category category) { return BigDecimal.ZERO; }

    default BigDecimal taxTotal() { return BigDecimal.ZERO; }
}
