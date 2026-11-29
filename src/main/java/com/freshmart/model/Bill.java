package com.freshmart.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * The result of the five-step bill calculation, kept with every order and invoice.
 *
 * @param productTotal     step 1: sum of unit price x quantity
 * @param discountApplied  true when productTotal is strictly greater than LKR 10,000
 * @param categoryCharges  per-category breakdown of subtotal, discount and tax
 * @param discountTotal    step 2: sum of the category discounts
 * @param deliveryFee      step 3: the delivery fee for the order
 * @param taxTotal         step 4: sum of the category taxes
 * @param finalAmount      step 5: productTotal - discountTotal + deliveryFee + taxTotal
 */
public record Bill(BigDecimal productTotal, boolean discountApplied, List<CategoryCharge> categoryCharges,
                   BigDecimal discountTotal, BigDecimal deliveryFee, BigDecimal taxTotal,
                   BigDecimal finalAmount) implements Serializable {

    public Bill {
        categoryCharges = List.copyOf(categoryCharges);
    }

    /** Discount and tax for the products of one category within an order. */
    public record CategoryCharge(Category category, BigDecimal subtotal, BigDecimal discount, BigDecimal tax,
                                 BigDecimal discountRate, BigDecimal taxRate) implements Serializable {
        public BigDecimal taxableAmount() { return subtotal.subtract(discount); }
    }
}
