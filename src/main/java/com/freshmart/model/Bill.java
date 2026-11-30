package com.freshmart.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

public record Bill(BigDecimal productTotal, boolean discountApplied, List<CategoryCharge> categoryCharges,
                   BigDecimal discountTotal, BigDecimal deliveryFee, BigDecimal taxTotal,
                   BigDecimal finalAmount) implements Serializable {

    public Bill {
        categoryCharges = List.copyOf(categoryCharges);
    }

    public record CategoryCharge(Category category, BigDecimal subtotal, BigDecimal discount, BigDecimal tax,
                                 BigDecimal discountRate, BigDecimal taxRate) implements Serializable {
        public BigDecimal taxableAmount() { return subtotal.subtract(discount); }
    }
}
