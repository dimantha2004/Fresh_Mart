package com.freshmart.billing;

import com.freshmart.pricing.PricingCatalogue;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Bill;
import com.freshmart.model.Category;
import com.freshmart.model.OrderItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Expected values below were worked out by hand from Table 1 of the brief. */
class BillingServiceTest {
    private static final PricingCatalogue PRICING = PricingCatalogue.standard();


    private static OrderItem item(Category category, String price, int qty) {
        return new OrderItem("X", "Test item", category, new BigDecimal(price), qty);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @Test
    @DisplayName("TC-BIL-01 Product total is the sum of unit price x quantity")
    void productTotal() {
        Bill bill = BillingService.calculate(List.of(item(Category.VEGETABLES, "380.00", 5), item(Category.VEGETABLES, "450.00", 4)), PRICING);
        assertMoney("3700.00", bill.productTotal()); // 1900 + 1800
    }

    @Test
    @DisplayName("TC-BIL-02 Order below LKR 10,000: no discount (Vegetables 3,000 -> 3,450)")
    void belowThreshold() {
        Bill bill = BillingService.calculate(List.of(item(Category.VEGETABLES, "1000.00", 3)), PRICING);
        assertFalse(bill.discountApplied());
        assertMoney("0.00", bill.discountTotal());
        assertMoney("300.00", bill.deliveryFee());
        assertMoney("150.00", bill.taxTotal());       // 5% of 3,000
        assertMoney("3450.00", bill.finalAmount());    // 3,000 + 300 + 150
    }

    @Test
    @DisplayName("TC-BIL-03 Order of exactly LKR 10,000 does NOT get the discount (boundary)")
    void exactlyThreshold() {
        Bill bill = BillingService.calculate(List.of(item(Category.VEGETABLES, "1000.00", 10)), PRICING);
        assertFalse(bill.discountApplied());
        assertMoney("10800.00", bill.finalAmount());   // 10,000 + 300 + 500 tax
    }

    @Test
    @DisplayName("TC-BIL-04 Order of LKR 10,000.01 gets the discount (boundary)")
    void justAboveThreshold() {
        Bill bill = BillingService.calculate(List.of(item(Category.VEGETABLES, "10000.01", 1)), PRICING);
        assertTrue(bill.discountApplied());
        assertMoney("500.00", bill.discountTotal());  // 5% of 10,000.01 = 500.0005 -> 500.00
        assertMoney("475.00", bill.taxTotal());       // 5% of 9,500.01 = 475.0005 -> 475.00
        assertMoney("10275.01", bill.finalAmount());
    }

    @Test
    @DisplayName("TC-BIL-05 Vegetables above LKR 10,000: 5% discount before tax, 5% tax, LKR 300 delivery")
    void vegetablesAboveThreshold() {
        Bill bill = BillingService.calculate(List.of(item(Category.VEGETABLES, "2000.00", 6)), PRICING);
        assertMoney("12000.00", bill.productTotal());
        assertMoney("600.00", bill.discountTotal());
        assertMoney("570.00", bill.taxTotal());       // 5% of (12,000 - 600)
        assertMoney("300.00", bill.deliveryFee());
        assertMoney("12270.00", bill.finalAmount());
    }

    @Test
    @DisplayName("TC-BIL-06 Dairy above LKR 10,000: 8% discount, 8% tax, LKR 400 delivery")
    void dairyRates() {
        Bill bill = BillingService.calculate(List.of(item(Category.DAIRY, "1500.00", 8)), PRICING);
        assertMoney("960.00", bill.discountTotal());
        assertMoney("883.20", bill.taxTotal());       // 8% of 11,040
        assertMoney("400.00", bill.deliveryFee());
        assertMoney("12323.20", bill.finalAmount());
    }

    @Test
    @DisplayName("TC-BIL-07 Household Essentials above LKR 10,000: 10% discount, 10% tax, LKR 500 delivery")
    void householdRates() {
        Bill bill = BillingService.calculate(List.of(item(Category.HOUSEHOLD_ESSENTIALS, "2500.00", 5)), PRICING);
        assertMoney("1250.00", bill.discountTotal());
        assertMoney("1125.00", bill.taxTotal());
        assertMoney("500.00", bill.deliveryFee());
        assertMoney("12875.00", bill.finalAmount());
    }

    @Test
    @DisplayName("TC-BIL-08 Fruits below threshold: 5% tax and LKR 350 delivery fee")
    void fruitsRates() {
        Bill bill = BillingService.calculate(List.of(item(Category.FRUITS, "1250.00", 4)), PRICING);
        assertMoney("250.00", bill.taxTotal());
        assertMoney("350.00", bill.deliveryFee());
        assertMoney("5600.00", bill.finalAmount());
    }

    @Test
    @DisplayName("TC-BIL-09 Mixed order above threshold: per-category discount and tax, highest delivery fee")
    void mixedAboveThreshold() {
        Bill bill = BillingService.calculate(List.of(item(Category.VEGETABLES, "2000.00", 3), item(Category.DAIRY, "1500.00", 4)), PRICING);
        assertTrue(bill.discountApplied());
        assertEquals(2, bill.categoryCharges().size());
        assertMoney("780.00", bill.discountTotal());  // 5% of 6,000 + 8% of 6,000
        assertMoney("726.60", bill.taxTotal());       // 5% of 5,700 + 8% of 5,520
        assertMoney("400.00", bill.deliveryFee());    // max(300, 400)
        assertMoney("12346.60", bill.finalAmount());
    }

    @Test
    @DisplayName("TC-BIL-10 Mixed order below threshold: no discount, tax per category")
    void mixedBelowThreshold() {
        Bill bill = BillingService.calculate(List.of(item(Category.VEGETABLES, "1000.00", 2), item(Category.HOUSEHOLD_ESSENTIALS, "1000.00", 3)), PRICING);
        assertMoney("0.00", bill.discountTotal());
        assertMoney("400.00", bill.taxTotal());       // 5% of 2,000 + 10% of 3,000
        assertMoney("500.00", bill.deliveryFee());
        assertMoney("5900.00", bill.finalAmount());
    }

    @Test
    @DisplayName("TC-BIL-11 Minimum order: Vegetables below LKR 2,000 rejected, exactly LKR 2,000 accepted")
    void minimumOrderSingleCategory() {
        List<OrderItem> below = List.of(item(Category.VEGETABLES, "1999.99", 1));
        assertThrows(ValidationException.class, () -> BillingService.checkMinimumOrder(below, BillingService.calculate(below, PRICING), PRICING));
        List<OrderItem> exact = List.of(item(Category.VEGETABLES, "2000.00", 1));
        assertDoesNotThrow(() -> BillingService.checkMinimumOrder(exact, BillingService.calculate(exact, PRICING), PRICING));
    }

    @Test
    @DisplayName("TC-BIL-12 Minimum order for mixed order uses the highest category minimum (Dairy 3,000)")
    void minimumOrderMixed() {
        List<OrderItem> items = List.of(item(Category.VEGETABLES, "2000.00", 1), item(Category.DAIRY, "500.00", 1));
        assertEquals(0, new BigDecimal("3000").compareTo(BillingService.requiredMinimum(items, PRICING)));
        assertThrows(ValidationException.class, () -> BillingService.checkMinimumOrder(items, BillingService.calculate(items, PRICING), PRICING));
    }

    @Test
    @DisplayName("TC-BIL-13 An empty item list cannot be billed")
    void emptyOrder() {
        assertThrows(ValidationException.class, () -> BillingService.calculate(List.of(), PRICING));
    }

    @Test
    @DisplayName("TC-BIL-14 Final amount = product total - discount + delivery fee + tax for every bill")
    void finalAmountFormula() {
        Bill bill = BillingService.calculate(List.of(item(Category.FRUITS, "1400.00", 3), item(Category.DAIRY, "1350.00", 5),
                item(Category.HOUSEHOLD_ESSENTIALS, "640.00", 2)), PRICING);
        BigDecimal expected = bill.productTotal().subtract(bill.discountTotal()).add(bill.deliveryFee()).add(bill.taxTotal());
        assertMoney(expected.toPlainString(), bill.finalAmount());
    }
}
