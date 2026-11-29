package com.freshmart.pattern;

import com.freshmart.TestFixture;
import com.freshmart.billing.BillComponent;
import com.freshmart.billing.BillingService;
import com.freshmart.billing.DeliveryFeeDecorator;
import com.freshmart.billing.DiscountDecorator;
import com.freshmart.billing.ProductTotalBill;
import com.freshmart.billing.TaxDecorator;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Bill;
import com.freshmart.model.Category;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Order;
import com.freshmart.model.OrderBuilder;
import com.freshmart.model.OrderItem;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.Product;
import com.freshmart.model.StockStatus;
import com.freshmart.model.state.CancelledState;
import com.freshmart.model.state.DeliveredState;
import com.freshmart.model.state.OrderState;
import com.freshmart.model.state.OutForDeliveryState;
import com.freshmart.model.state.PlacedState;
import com.freshmart.model.state.PreparingState;
import com.freshmart.notification.Notification;
import com.freshmart.notification.OrderObserver;
import com.freshmart.notification.OrderStatusPublisher;
import com.freshmart.pricing.PricingCatalogue;
import com.freshmart.pricing.PricingStrategy;
import com.freshmart.Services;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.freshmart.TestFixture.TODAY;
import static com.freshmart.TestFixture.TOMORROW;
import static com.freshmart.TestFixture.items;
import static org.junit.jupiter.api.Assertions.*;

class DesignPatternTest {
    @TempDir Path dir;
    private TestFixture f;
    private Customer nimal;

    @BeforeEach
    void setUp() {
        f = TestFixture.withProducts(dir);
        nimal = f.registerNimal();
    }

    private Product product(String id) { return f.services.products().getProduct(id); }

    private OrderBuilder validBuilder() {
        return new OrderBuilder(TODAY, PricingCatalogue.standard()).customer(nimal)
                .deliveryDate(TOMORROW).deliverySlot(DeliverySlot.MORNING);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but was " + actual);
    }

    private Order place() {
        return f.services.orders().placeOrder(nimal, items("V001", 3), TOMORROW, DeliverySlot.MORNING);
    }

    // ----- Builder -----

    @Test
    @DisplayName("TC-BLD-01 Builder creates a Placed order from its steps and merges a repeated product")
    void builderBuilds() {
        Order order = validBuilder().addProduct(product("V001"), 2).addProduct(product("V001"), 1)
                .initialState(new PlacedState()).build(() -> "ORD-TEST", LocalDateTime.now(TestFixture.CLOCK));
        assertEquals(OrderStatus.PLACED, order.getStatus());
        assertEquals(1, order.getItems().size());
        assertEquals(3, order.getTotalUnits());
        assertEquals(50, f.stockOf("V001"), "building alone must not take stock");
    }

    @Test
    @DisplayName("TC-BLD-02 Builder rejects a missing customer and uses no order number")
    void builderNeedsCustomer() {
        AtomicInteger numbers = new AtomicInteger();
        OrderBuilder builder = new OrderBuilder(TODAY, PricingCatalogue.standard())
                .deliveryDate(TOMORROW).deliverySlot(DeliverySlot.MORNING).addProduct(product("V001"), 3);
        assertThrows(ValidationException.class,
                () -> builder.build(() -> "ORD-" + numbers.incrementAndGet(), LocalDateTime.now(TestFixture.CLOCK)));
        assertEquals(0, numbers.get());
    }

    @Test
    @DisplayName("TC-BLD-03 Builder rejects any initial state other than Placed")
    void builderInitialState() {
        OrderBuilder builder = validBuilder().addProduct(product("V001"), 3).initialState(new DeliveredState());
        assertThrows(ValidationException.class, () -> builder.build(() -> "X", LocalDateTime.now(TestFixture.CLOCK)));
    }

    @Test
    @DisplayName("TC-BLD-04 Builder checks the combined quantity of a repeated product")
    void builderCombinedQuantity() {
        OrderBuilder builder = validBuilder().addProduct(product("V001"), 30).addProduct(product("V001"), 21);
        assertThrows(ValidationException.class, () -> builder.build(() -> "X", LocalDateTime.now(TestFixture.CLOCK)));
    }

    @Test
    @DisplayName("TC-BLD-05 Builder rejects zero and negative quantities")
    void builderQuantity() {
        assertThrows(ValidationException.class, () -> validBuilder().addProduct(product("V001"), 0));
        assertThrows(ValidationException.class, () -> validBuilder().addProduct(product("V001"), -1));
    }

    // ----- State -----

    @Test
    @DisplayName("TC-STA-01 Placed, Confirmed and Preparing states allow cancellation")
    void cancellableStates() {
        OrderState state = new PlacedState();
        for (int i = 0; i < 3; i++) {
            assertTrue(state.canCancel());
            assertEquals(OrderStatus.CANCELLED, state.cancel().status());
            state = state.next();
        }
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, state.status());
    }

    @Test
    @DisplayName("TC-STA-02 Out for Delivery can only move to Delivered")
    void outForDeliveryState() {
        OrderState state = new OutForDeliveryState();
        assertFalse(state.canCancel());
        assertThrows(ValidationException.class, state::cancel);
        assertEquals(OrderStatus.DELIVERED, state.next().status());
    }

    @Test
    @DisplayName("TC-STA-03 Delivered and Cancelled are final states")
    void finalStates() {
        for (OrderState state : List.of(new DeliveredState(), new CancelledState())) {
            assertThrows(ValidationException.class, state::next);
            assertThrows(ValidationException.class, state::cancel);
        }
    }

    @Test
    @DisplayName("TC-STA-04 The order state survives saving and reopening the data file")
    void statePersists() {
        Order order = place();
        f.services.orders().advanceStatus(order.getOrderId());
        f.services.orders().advanceStatus(order.getOrderId());
        Order reopened = f.reopen().orders().getOrder(order.getOrderId());
        assertEquals(new PreparingState(), reopened.getState());
        assertTrue(reopened.canCancel());
    }

    // ----- Strategy -----

    @Test
    @DisplayName("TC-STG-01 Each category strategy returns its Table 1 rules")
    void standardStrategies() {
        String[][] table = {{"300", "2000", "0.05"}, {"350", "2500", "0.05"}, {"400", "3000", "0.08"}, {"500", "4000", "0.10"}};
        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            PricingStrategy s = PricingCatalogue.standard().of(categories[i]);
            assertMoney(table[i][0], s.deliveryFee());
            assertMoney(table[i][1], s.minimumOrderValue());
            assertMoney(table[i][2], s.discountRate());
            assertMoney(table[i][2], s.taxRate());
        }
    }

    @Test
    @DisplayName("TC-STG-02 A new strategy changes the bill without changing billing code, and old bills keep their rates")
    void swappedStrategy() {
        PricingStrategy promotion = new PricingStrategy() {
            public BigDecimal deliveryFee() { return BigDecimal.ZERO; }
            public BigDecimal minimumOrderValue() { return new BigDecimal("500"); }
            public BigDecimal discountRate() { return new BigDecimal("0.20"); }
            public BigDecimal taxRate() { return new BigDecimal("0.01"); }
        };
        List<OrderItem> basket = List.of(new OrderItem("V001", "Carrots", Category.VEGETABLES, new BigDecimal("1000.00"), 11));
        Bill standard = BillingService.calculate(basket, PricingCatalogue.standard());
        Bill changed = BillingService.calculate(basket, PricingCatalogue.standard().with(Category.VEGETABLES, promotion));
        assertMoney("11272.50", standard.finalAmount()); // 11,000 - 550 + 300 + 522.50
        assertMoney("8888.00", changed.finalAmount());   // 11,000 - 2,200 + 0 + 88
        assertMoney("0.05", standard.categoryCharges().get(0).discountRate());
        assertMoney("0.20", changed.categoryCharges().get(0).discountRate());
    }

    // ----- Decorator -----

    @Test
    @DisplayName("TC-DEC-01 Each decorator layer adds exactly one step to the amount")
    void decoratorLayers() {
        PricingCatalogue pricing = PricingCatalogue.standard();
        BillComponent total = new ProductTotalBill(List.of(
                new OrderItem("D001", "Milk", Category.DAIRY, new BigDecimal("1500.00"), 8)));
        BillComponent discounted = new DiscountDecorator(total, pricing);
        BillComponent delivered = new DeliveryFeeDecorator(discounted, pricing);
        BillComponent taxed = new TaxDecorator(delivered, pricing);
        assertMoney("12000", total.amount());
        assertMoney("11040", discounted.amount());   // - 960
        assertMoney("11440", delivered.amount());    // + 400
        assertMoney("12323.20", taxed.amount());     // + 883.20 tax on 11,040 (fee not taxed)
    }

    // ----- Observer -----

    @Test
    @DisplayName("TC-OBS-01 Placing, every status change and cancelling each notify the customer")
    void customerIsNotified() {
        Order delivered = place();
        for (int i = 0; i < 4; i++) f.services.orders().advanceStatus(delivered.getOrderId());
        Order cancelled = place();
        f.services.orders().cancelOrder(nimal, cancelled.getOrderId());
        List<Notification> received = f.services.notifications().notificationsFor(nimal);
        assertEquals(7, received.size());
        assertEquals(OrderStatus.CANCELLED, received.get(0).status());
        assertTrue(received.stream().anyMatch(n -> n.status() == OrderStatus.OUT_FOR_DELIVERY));
        assertTrue(received.stream().anyMatch(n -> n.status() == OrderStatus.DELIVERED));
        assertTrue(received.get(received.size() - 1).message().contains("has been placed"));
    }

    @Test
    @DisplayName("TC-OBS-02 Rejected actions send nothing, and other customers see nothing")
    void noFalseNotifications() {
        assertThrows(ValidationException.class,
                () -> f.services.orders().placeOrder(nimal, items("V001", 1), TOMORROW, DeliverySlot.MORNING));
        assertTrue(f.services.notifications().notificationsFor(nimal).isEmpty());
        Order order = place();
        for (int i = 0; i < 3; i++) f.services.orders().advanceStatus(order.getOrderId());
        assertThrows(ValidationException.class, () -> f.services.orders().cancelOrder(nimal, order.getOrderId()));
        assertEquals(4, f.services.notifications().notificationsFor(nimal).size());
        Customer other = f.services.customers().register("199512345V", "Kavindi Silva", "0719876543",
                "45 Temple Road, Kandy", "kavindi@example.com", "Secret123");
        assertTrue(f.services.notifications().notificationsFor(other).isEmpty());
    }

    @Test
    @DisplayName("TC-OBS-03 Observers can subscribe and unsubscribe")
    void subscribeUnsubscribe() {
        Order order = place();
        OrderStatusPublisher publisher = new OrderStatusPublisher();
        List<OrderStatus> seen = new ArrayList<>();
        OrderObserver observer = (o, previous) -> seen.add(o.getStatus());
        publisher.subscribe(observer);
        publisher.publish(order, null);
        publisher.unsubscribe(observer);
        publisher.publish(order, null);
        assertEquals(List.of(OrderStatus.PLACED), seen);
    }

    @Test
    @DisplayName("TC-OBS-04 Notifications are saved with the order")
    void notificationsPersist() {
        place();
        Services reopened = f.reopen();
        assertEquals(1, reopened.notifications().notificationsFor(nimal).size());
    }

    // ----- Stock status set by the administrator -----

    @Test
    @DisplayName("TC-STK-05 Administrator can set a status, which blocks ordering until stock changes")
    void manualStockStatus() {
        f.services.products().updateStockStatus("V001", StockStatus.OUT_OF_STOCK);
        assertEquals(StockStatus.OUT_OF_STOCK, product("V001").getStockStatus());
        assertThrows(ValidationException.class, this::place);
        f.services.products().updateStock("V001", 60);
        assertEquals(StockStatus.IN_STOCK, product("V001").getStockStatus());
    }

    @Test
    @DisplayName("TC-STK-06 A product with no units cannot be set to In Stock")
    void emptyProductStaysOut() {
        assertThrows(ValidationException.class, () -> f.services.products().updateStockStatus("F001", StockStatus.IN_STOCK));
        assertEquals(StockStatus.OUT_OF_STOCK, product("F001").getStockStatus());
    }

    @Test
    @DisplayName("TC-STK-07 Editing other details keeps a status the administrator set")
    void editKeepsStatus() {
        f.services.products().updateStockStatus("V001", StockStatus.LOW_STOCK);
        f.services.products().updateProduct("V001", "Baby Carrots", Category.VEGETABLES, new BigDecimal("1000"), 50);
        assertEquals(StockStatus.LOW_STOCK, product("V001").getStockStatus());
    }
}
