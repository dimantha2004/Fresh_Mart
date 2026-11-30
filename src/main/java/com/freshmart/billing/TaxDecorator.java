package com.freshmart.billing;

import com.freshmart.model.Category;
import com.freshmart.pricing.PricingCatalogue;

import java.math.BigDecimal;

/** The delivery fee is not taxed. */
public class TaxDecorator extends BillDecorator {
    private final PricingCatalogue pricing;

    public TaxDecorator(BillComponent wrapped, PricingCatalogue pricing) {
        super(wrapped);
        this.pricing = pricing;
    }

    @Override
    public BigDecimal taxFor(Category category) {
        BigDecimal subtotal = categorySubtotals().get(category);
        return subtotal == null ? BigDecimal.ZERO : pricing.of(category).taxOn(subtotal.subtract(discountFor(category)));
    }

    @Override
    public BigDecimal taxTotal() {
        return categorySubtotals().keySet().stream().map(this::taxFor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public BigDecimal amount() { return wrapped.amount().add(taxTotal()); }
}
