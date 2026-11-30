package com.freshmart.billing;

import com.freshmart.exception.ValidationException;
import com.freshmart.model.Bill;
import com.freshmart.model.Bill.CategoryCharge;
import com.freshmart.model.OrderItem;
import com.freshmart.pricing.PricingCatalogue;
import com.freshmart.pricing.PricingStrategy;
import com.freshmart.util.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Mixed orders use the highest delivery fee and the highest minimum order value. */
public final class BillingService {

    public static final BigDecimal DISCOUNT_THRESHOLD = new BigDecimal("10000");

    private BillingService() { }

    public static Bill calculate(List<OrderItem> items, PricingCatalogue pricing) {
        if (items == null || items.isEmpty()) throw new ValidationException("An order must contain at least one product.");

        BillComponent productTotal = new ProductTotalBill(items);
        DiscountDecorator discounted = new DiscountDecorator(productTotal, pricing);
        BillComponent delivered = new DeliveryFeeDecorator(discounted, pricing);
        BillComponent taxed = new TaxDecorator(delivered, pricing);

        List<CategoryCharge> charges = new ArrayList<>();
        taxed.categorySubtotals().forEach((category, subtotal) -> {
            PricingStrategy strategy = pricing.of(category);
            charges.add(new CategoryCharge(category, Money.round(subtotal), Money.round(taxed.discountFor(category)),
                    Money.round(taxed.taxFor(category)), strategy.discountRate(), strategy.taxRate()));
        });

        return new Bill(Money.round(productTotal.amount()), discounted.isEligible(), charges,
                Money.round(taxed.discountTotal()), Money.round(taxed.deliveryFee()), Money.round(taxed.taxTotal()),
                Money.round(taxed.amount()));
    }

    public static BigDecimal requiredMinimum(List<OrderItem> items, PricingCatalogue pricing) {
        BigDecimal minimum = BigDecimal.ZERO;
        for (OrderItem item : items) minimum = minimum.max(pricing.of(item.category()).minimumOrderValue());
        return minimum;
    }

    public static void checkMinimumOrder(List<OrderItem> items, Bill bill, PricingCatalogue pricing) {
        BigDecimal minimum = requiredMinimum(items, pricing);
        if (bill.productTotal().compareTo(minimum) < 0) {
            throw new ValidationException("The minimum order value for these products is " + Money.format(minimum)
                    + " but the product total is " + Money.format(bill.productTotal()) + ".");
        }
    }
}
