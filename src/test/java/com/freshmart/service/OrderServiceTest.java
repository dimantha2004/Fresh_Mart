package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.exception.InsufficientStockException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Invoice;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.Services;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Map;

import static com.freshmart.TestFixture.TODAY;
import static com.freshmart.TestFixture.TOMORROW;
import static com.freshmart.TestFixture.items;
import static org.junit.jupiter.api.Assertions.*;

class OrderServiceTest {
    @TempDir Path dir;
    private TestFixture f;
    private OrderService orders;
    private Customer nimal;

    @BeforeEach
    void setUp() {
        f = TestFixture.withProducts(dir);
        orders = f.services.orders();
        nimal = f.registerNimal();
    }

    private Order place(Map<String, Integer> items) {
        return orders.placeOrder(nimal, items, TOMORROW, DeliverySlot.MORNING);
    }

    @Test
    @DisplayName("TC-ORD-01 Valid order is created as Placed, stock is reduced and an invoice is issued")
    void placeOrderSuccess() {
        Order order = place(items("V001", 3));
        assertEquals(OrderStatus.PLACED, order.getStatus());
        assertEquals(47, f.stockOf("V001"));
        assertEquals(1, order.getItems().size());
        assertEquals(0, new BigDecimal("3450.00").compareTo(order.getBill().finalAmount()));
        Invoice invoice = orders.getInvoice(order.getOrderId());
        assertEquals("200012345678", invoice.customerNic());
        assertEquals(order.getBill(), invoice.bill());
        assertEquals(TOMORROW, invoice.deliveryDate());
    }

    @Test
    @DisplayName("TC-ORD-02 Order with no products is rejected")
    void emptyOrder() {
        assertThrows(ValidationException.class, () -> place(items()));
        assertEquals(0, orders.count());
    }

    @Test
    @DisplayName("TC-ORD-03 Order containing an Out of Stock product is rejected")
    void outOfStockProduct() {
        ValidationException e = assertThrows(ValidationException.class, () -> place(items("F001", 1, "F002", 2)));
        assertTrue(e.getMessage().contains("Out of Stock"));
        assertEquals(30, f.stockOf("F002"));
    }

    @Test
    @DisplayName("TC-ORD-04 Quantity above available stock is rejected")
    void insufficientStock() {
        assertThrows(InsufficientStockException.class, () -> place(items("V001", 51)));
        assertEquals(50, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-ORD-05 If one line fails, no stock is taken for any line (all-or-nothing)")
    void rejectedOrderChangesNothing() {
        assertThrows(InsufficientStockException.class, () -> place(items("V001", 3, "D001", 21)));
        assertEquals(50, f.stockOf("V001"));
        assertEquals(20, f.stockOf("D001"));
        assertEquals(0, orders.count());
    }

    @Test
    @DisplayName("TC-ORD-06 Same-day delivery is rejected")
    void sameDayDelivery() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> orders.placeOrder(nimal, items("V001", 3), TODAY, DeliverySlot.MORNING));
        assertTrue(e.getMessage().contains("Same-day"));
    }

    @Test
    @DisplayName("TC-ORD-07 Delivery date in the past is rejected")
    void pastDelivery() {
        assertThrows(ValidationException.class, () -> orders.placeOrder(nimal, items("V001", 3), TODAY.minusDays(1), DeliverySlot.MORNING));
    }

    @Test
    @DisplayName("TC-ORD-08 Missing delivery date or time slot is rejected")
    void missingDeliveryDetails() {
        assertThrows(ValidationException.class, () -> orders.placeOrder(nimal, items("V001", 3), null, DeliverySlot.MORNING));
        assertThrows(ValidationException.class, () -> orders.placeOrder(nimal, items("V001", 3), TOMORROW, null));
        assertEquals(50, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-ORD-09 Order below the category minimum order value is rejected")
    void belowMinimumOrder() {
        assertThrows(ValidationException.class, () -> place(items("V001", 1))); // 1,000 < 2,000
        assertEquals(50, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-ORD-10 A Low Stock product is rejected: only In Stock products can be ordered")
    void lowStockIsRejected() {
        ValidationException e = assertThrows(ValidationException.class, () -> place(items("H001", 5)));
        assertTrue(e.getMessage().contains("Low Stock"));
        assertEquals(5, f.stockOf("H001"));
        assertEquals(0, orders.count());
    }

    @Test
    @DisplayName("TC-ORD-11 Cancelling a Placed order sets Cancelled and restores stock")
    void cancelPending() {
        Order order = place(items("V001", 3, "D001", 2));
        orders.cancelOrder(nimal, order.getOrderId());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals(50, f.stockOf("V001"));
        assertEquals(20, f.stockOf("D001"));
    }

    @Test
    @DisplayName("TC-ORD-12 Orders can be cancelled while Confirmed or Preparing")
    void cancelConfirmedAndPreparing() {
        Order a = place(items("V001", 3));
        orders.advanceStatus(a.getOrderId());                       // Confirmed
        assertDoesNotThrow(() -> orders.cancelOrder(nimal, a.getOrderId()));
        Order b = place(items("V001", 3));
        orders.advanceStatus(b.getOrderId());
        orders.advanceStatus(b.getOrderId());                       // Preparing
        assertDoesNotThrow(() -> orders.cancelOrder(nimal, b.getOrderId()));
        assertEquals(50, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-ORD-13 Cancelling once Out for Delivery is rejected and stock is not restored")
    void cancelOutForDelivery() {
        Order order = place(items("V001", 3));
        for (int i = 0; i < 3; i++) orders.advanceStatus(order.getOrderId());
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
        assertThrows(ValidationException.class, () -> orders.cancelOrder(nimal, order.getOrderId()));
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
        assertEquals(47, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-ORD-14 Cancelling the same order twice does not restore stock twice")
    void noDoubleRestore() {
        Order order = place(items("V001", 3));
        orders.cancelOrder(nimal, order.getOrderId());
        assertThrows(ValidationException.class, () -> orders.cancelOrder(nimal, order.getOrderId()));
        assertEquals(50, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-ORD-15 A customer cannot cancel another customer's order")
    void cancelOtherCustomersOrder() {
        Order order = place(items("V001", 3));
        Customer other = f.services.customers().register("199512345V", "Kavindi Silva", "0719876543",
                "45 Temple Road, Kandy", "kavindi@example.com", "Secret123");
        assertThrows(ValidationException.class, () -> orders.cancelOrder(other, order.getOrderId()));
        assertEquals(OrderStatus.PLACED, order.getStatus());
    }

    @Test
    @DisplayName("TC-ORD-16 Status follows Placed > Confirmed > Preparing > Out for Delivery > Delivered, then stops")
    void statusWorkflow() {
        Order order = place(items("V001", 3));
        assertEquals(OrderStatus.CONFIRMED, orders.advanceStatus(order.getOrderId()));
        assertEquals(OrderStatus.PREPARING, orders.advanceStatus(order.getOrderId()));
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, orders.advanceStatus(order.getOrderId()));
        assertEquals(OrderStatus.DELIVERED, orders.advanceStatus(order.getOrderId()));
        assertThrows(ValidationException.class, () -> orders.advanceStatus(order.getOrderId()));
        assertThrows(ValidationException.class, () -> orders.cancelOrder(order.getOrderId()));
    }

    @Test
    @DisplayName("TC-ORD-17 Confirmation queue confirms the oldest order first (FIFO)")
    void pendingQueueFifo() {
        Order first = place(items("V001", 3));
        Order second = place(items("D001", 2));
        assertEquals(first, orders.pendingQueue().peek());
        assertEquals(first, orders.confirmNextPending().orElseThrow());
        assertEquals(OrderStatus.CONFIRMED, first.getStatus());
        assertEquals(OrderStatus.PLACED, second.getStatus());
        assertEquals(second, orders.confirmNextPending().orElseThrow());
        assertTrue(orders.confirmNextPending().isEmpty());
    }

    @Test
    @DisplayName("TC-ORD-18 Order history lists only the customer's own orders")
    void orderHistory() {
        place(items("V001", 3));
        place(items("D001", 2));
        Customer other = f.services.customers().register("199512345V", "Kavindi Silva", "0719876543",
                "45 Temple Road, Kandy", "kavindi@example.com", "Secret123");
        orders.placeOrder(other, items("F002", 2), TOMORROW, DeliverySlot.EVENING);
        assertEquals(2, orders.ordersFor(nimal).size());
        assertEquals(1, orders.ordersFor(other).size());
    }

    @Test
    @DisplayName("TC-INV-06 Invoice keeps the original price and customer details after later changes")
    void invoiceIsSnapshot() {
        Order order = place(items("V001", 3));
        f.services.products().updateProduct("V001", "Organic Carrots", com.freshmart.model.Category.VEGETABLES, new BigDecimal("5000"), 47);
        f.services.customers().updateProfile(nimal, "Nimal P. Perera", "0770000000", "New address, Galle", "nimal@example.com");
        Invoice invoice = orders.getInvoice(order.getOrderId());
        assertEquals("Carrots", invoice.items().get(0).productName());
        assertEquals(0, new BigDecimal("1000.00").compareTo(invoice.items().get(0).unitPrice()));
        assertEquals("12 Galle Road, Colombo 03", invoice.deliveryAddress());
    }

    @Test
    @DisplayName("TC-PER-01 Orders, stock and customers are still there after the data file is reopened")
    void persistence() {
        Order order = place(items("V001", 3));
        Services reopened = f.reopen();
        assertEquals(47, reopened.products().getProduct("V001").getStockQuantity());
        assertEquals(OrderStatus.PLACED, reopened.orders().getOrder(order.getOrderId()).getStatus());
        assertNotNull(reopened.auth().loginCustomer("nimal@example.com", "Secret123"));
        assertNotNull(reopened.orders().getInvoice(order.getOrderId()));
    }

    @Test
    @DisplayName("TC-OBS-05 A failing observer leaves stock, orders and notifications unchanged")
    void failingObserverChangesNothing() {
        var publisher = new com.freshmart.notification.OrderStatusPublisher();
        publisher.subscribe((order, previous) -> { throw new IllegalStateException("observer failed"); });
        OrderService failing = new OrderService(f.db, TestFixture.CLOCK,
                com.freshmart.pricing.PricingCatalogue.standard(), publisher);
        assertThrows(IllegalStateException.class,
                () -> failing.placeOrder(nimal, items("V001", 3), TOMORROW, DeliverySlot.MORNING));
        assertEquals(50, f.stockOf("V001"));
        assertEquals(0, orders.count());
    }
}
