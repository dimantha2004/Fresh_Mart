package com.freshmart.billing;

import com.freshmart.model.Category;

import java.math.BigDecimal;
import java.util.Map;

/**
 * DECORATOR pattern: the component. A bill starts as the product total and each decorator wraps it
 * to add one step. {@link #amount()} is the amount after all the layers so far.
 */
public interface BillComponent {

    BigDecimal amount();

    /** Product value of each category on the bill. */
    Map<Category, BigDecimal> categorySubtotals();

    default BigDecimal discountFor(Category category) { return BigDecimal.ZERO; }

    default BigDecimal discountTotal() { return BigDecimal.ZERO; }

    default BigDecimal deliveryFee() { return BigDecimal.ZERO; }

    default BigDecimal taxFor(Category category) { return BigDecimal.ZERO; }

    default BigDecimal taxTotal() { return BigDecimal.ZERO; }
}
