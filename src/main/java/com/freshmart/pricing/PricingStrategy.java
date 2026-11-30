package com.freshmart.pricing;

import com.freshmart.util.Money;

import java.math.BigDecimal;

/** Strategy pattern: pricing rules for one category. */
public interface PricingStrategy {

    BigDecimal deliveryFee();

    BigDecimal minimumOrderValue();

    BigDecimal discountRate();

    BigDecimal taxRate();

    default BigDecimal discountOn(BigDecimal categorySubtotal) {
        return Money.round(categorySubtotal.multiply(discountRate()));
    }

    default BigDecimal taxOn(BigDecimal taxableAmount) {
        return Money.round(taxableAmount.multiply(taxRate()));
    }
}
