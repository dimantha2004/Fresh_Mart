package com.freshmart.billing;

import com.freshmart.model.Category;
import com.freshmart.pricing.PricingCatalogue;

import java.math.BigDecimal;

/** Step 2: takes off the category discounts when the product total is more than LKR 10,000. */
public class DiscountDecorator extends BillDecorator {
    private final PricingCatalogue pricing;

    public DiscountDecorator(BillComponent wrapped, PricingCatalogue pricing) {
        super(wrapped);
        this.pricing = pricing;
    }

    public boolean isEligible() {
        BigDecimal productTotal = categorySubtotals().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return productTotal.compareTo(BillingService.DISCOUNT_THRESHOLD) > 0;
    }

    @Override
    public BigDecimal discountFor(Category category) {
        BigDecimal subtotal = categorySubtotals().get(category);
        return subtotal != null && isEligible() ? pricing.of(category).discountOn(subtotal) : BigDecimal.ZERO;
    }

    @Override
    public BigDecimal discountTotal() {
        return categorySubtotals().keySet().stream().map(this::discountFor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public BigDecimal amount() { return wrapped.amount().subtract(discountTotal()); }
}
