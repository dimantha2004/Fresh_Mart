package com.freshmart.billing;

import com.freshmart.model.Category;
import com.freshmart.pricing.PricingCatalogue;

import java.math.BigDecimal;

/** Step 3: adds one delivery fee, the highest among the categories on the bill. */
public class DeliveryFeeDecorator extends BillDecorator {
    private final PricingCatalogue pricing;

    public DeliveryFeeDecorator(BillComponent wrapped, PricingCatalogue pricing) {
        super(wrapped);
        this.pricing = pricing;
    }

    @Override
    public BigDecimal deliveryFee() {
        BigDecimal fee = BigDecimal.ZERO;
        for (Category category : categorySubtotals().keySet()) fee = fee.max(pricing.of(category).deliveryFee());
        return fee;
    }

    @Override
    public BigDecimal amount() { return wrapped.amount().add(deliveryFee()); }
}
