package com.freshmart;

import com.freshmart.model.Category;
import com.freshmart.model.Customer;
import com.freshmart.repository.Database;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

/** Builds a fresh database with known products so each test starts from the same state. */
public final class TestFixture {
    /** "Today" for every test: 1 December 2026. */
    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    public static final LocalDate TOMORROW = TODAY.plusDays(1);

    public final InMemoryStorage storage = new InMemoryStorage();
    public final Path imageFolder;
    public final Database db;
    public final Services services;

    private TestFixture(Path dir) {
        this.imageFolder = dir.resolve("product-images");
        this.db = new Database(storage);
        this.services = Services.create(db, CLOCK, imageFolder);
    }

    /** The services as they would be after restarting the application. */
    public Services reopen() { return Services.create(new Database(storage), CLOCK, imageFolder); }

    public static TestFixture empty(Path dir) { return new TestFixture(dir); }

    /**
     * V001 Vegetables 1000.00 x50 | D001 Dairy 1500.00 x20 | F001 Fruits 600.00 x0 (out of stock)
     * H001 Household 1000.00 x5 (low stock) | F002 Fruits 1250.00 x30
     */
    public static TestFixture withProducts(Path dir) {
        TestFixture f = new TestFixture(dir);
        f.services.products().addProduct("V001", "Carrots", Category.VEGETABLES, new BigDecimal("1000.00"), 50);
        f.services.products().addProduct("D001", "Fresh Milk", Category.DAIRY, new BigDecimal("1500.00"), 20);
        f.services.products().addProduct("F001", "Oranges", Category.FRUITS, new BigDecimal("600.00"), 0);
        f.services.products().addProduct("H001", "Floor Cleaner", Category.HOUSEHOLD_ESSENTIALS, new BigDecimal("1000.00"), 5);
        f.services.products().addProduct("F002", "Red Apples", Category.FRUITS, new BigDecimal("1250.00"), 30);
        return f;
    }

    public Customer registerNimal() {
        return services.customers().register("200012345678", "Nimal Perera", "0771234567",
                "12 Galle Road, Colombo 03", "nimal@example.com", "Secret123");
    }

    public int stockOf(String productId) { return services.products().getProduct(productId).getStockQuantity(); }

    public static Map<String, Integer> items(Object... idQuantityPairs) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < idQuantityPairs.length; i += 2) map.put((String) idQuantityPairs[i], (Integer) idQuantityPairs[i + 1]);
        return map;
    }
}
