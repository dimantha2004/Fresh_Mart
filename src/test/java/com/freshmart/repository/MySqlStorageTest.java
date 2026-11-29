package com.freshmart.repository;

import com.freshmart.Services;
import com.freshmart.TestFixture;
import com.freshmart.model.Category;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.StockStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs against a real MySQL server using a separate database, freshmart_test, which is dropped
 * before each test. The tests are skipped if no server accepts the db.properties login.
 */
class MySqlStorageTest {
    @TempDir Path dir;
    private final DatabaseConfig config = DatabaseConfig.load().withSchema("freshmart_test");

    @BeforeEach
    void cleanSchema() {
        try (Connection c = DriverManager.getConnection(config.url(), config.user(), config.password());
             Statement s = c.createStatement()) {
            s.execute("DROP DATABASE freshmart_test");
            s.execute("CREATE DATABASE freshmart_test");
        } catch (SQLException e) {
            assumeTrue(false, "MySQL not available: " + e.getMessage());
        }
    }

    private Services open() {
        return Services.create(new Database(new MySqlStorage(config)), TestFixture.CLOCK, dir);
    }

    private Order placeSampleOrder(Services services) {
        services.products().addProduct("V001", "Carrots", Category.VEGETABLES, new BigDecimal("1000.00"), 50);
        services.products().addProduct("D001", "Fresh Milk", Category.DAIRY, new BigDecimal("1500.00"), 20);
        Customer nimal = services.customers().register("200012345678", "Nimal Perera", "0771234567",
                "12 Galle Road, Colombo 03", "nimal@example.com", "Secret123");
        return services.orders().placeOrder(nimal, TestFixture.items("V001", 8, "D001", 3),
                TestFixture.TOMORROW, DeliverySlot.MORNING);
    }

    @Test
    @DisplayName("TC-DB-01 Products, customers, orders, invoices and notifications survive a restart")
    void roundTrip() {
        Services first = open();
        Order order = placeSampleOrder(first);
        first.products().updateStockStatus("D001", StockStatus.OUT_OF_STOCK);
        first.orders().advanceStatus(order.getOrderId());

        Services second = open();
        Order loaded = second.orders().getOrder(order.getOrderId());
        assertEquals(OrderStatus.CONFIRMED, loaded.getStatus());
        assertTrue(loaded.canCancel());
        assertEquals(order.getItems().size(), loaded.getItems().size());
        assertEquals(0, order.getBill().finalAmount().compareTo(loaded.getBill().finalAmount()));
        assertEquals(2, loaded.getBill().categoryCharges().size());
        assertEquals(42, second.products().getProduct("V001").getStockQuantity());
        assertEquals(StockStatus.OUT_OF_STOCK, second.products().getProduct("D001").getStockStatus());
        assertEquals("Nimal Perera", second.orders().getInvoice(order.getOrderId()).customerName());
        Customer nimal = second.auth().loginCustomer("nimal@example.com", "Secret123");
        assertEquals(2, second.notifications().notificationsFor(nimal).size());
    }

    @Test
    @DisplayName("TC-DB-02 The product image path is stored in the database")
    void imagePath() {
        Services first = open();
        placeSampleOrder(first);
        first.products().getProduct("V001").setImagePath("product-images/V001.jpg");
        first.products().updateStock("V001", 40); // any save writes the product row
        assertEquals("product-images/V001.jpg", open().products().getProduct("V001").getImagePath());
    }

    @Test
    @DisplayName("TC-DB-03 Order numbers continue after a restart")
    void counters() {
        Order order = placeSampleOrder(open());
        Services second = open();
        Customer nimal = second.auth().loginCustomer("nimal@example.com", "Secret123");
        Order next = second.orders().placeOrder(nimal, TestFixture.items("V001", 3), TestFixture.TOMORROW, DeliverySlot.EVENING);
        assertEquals("ORD-000001", order.getOrderId());
        assertEquals("ORD-000002", next.getOrderId());
    }

    @Test
    @DisplayName("TC-DB-04 A failed save is rolled back and leaves the stored data unchanged")
    void rollback() {
        Services services = open();
        placeSampleOrder(services);
        // A name longer than the column makes MySQL reject the save part-way through.
        assertThrows(StorageException.class,
                () -> services.products().updateProduct("V001", "x".repeat(300), Category.VEGETABLES, new BigDecimal("1"), 1));
        assertEquals("Carrots", services.products().getProduct("V001").getName(), "memory reloaded");
        assertEquals("Carrots", open().products().getProduct("V001").getName(), "database unchanged");
        assertEquals(1, open().orders().count());
    }
}
