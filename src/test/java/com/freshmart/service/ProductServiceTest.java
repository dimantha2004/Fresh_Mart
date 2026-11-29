package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.algorithm.ProductSortOption;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Category;
import com.freshmart.model.Product;
import com.freshmart.model.StockStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductServiceTest {
    @TempDir Path dir;
    private TestFixture f;
    private ProductService products;

    @BeforeEach
    void setUp() {
        f = TestFixture.withProducts(dir);
        products = f.services.products();
    }

    private static List<String> ids(List<Product> list) { return list.stream().map(Product::getProductId).toList(); }

    // ---------- Product management ----------

    @Test
    @DisplayName("TC-PRD-01 Add a valid product")
    void addProduct() {
        Product p = products.addProduct("v002", "Leeks", Category.VEGETABLES, new BigDecimal("240"), 80);
        assertEquals("V002", p.getProductId());
        assertEquals(6, products.count());
        assertEquals(StockStatus.IN_STOCK, p.getStockStatus());
    }

    @Test
    @DisplayName("TC-PRD-02 Duplicate product ID is rejected (case-insensitive)")
    void duplicateId() {
        assertThrows(ValidationException.class, () -> products.addProduct("v001", "Other", Category.VEGETABLES, BigDecimal.TEN, 1));
        assertEquals(5, products.count());
    }

    @Test
    @DisplayName("TC-PRD-03 Zero or negative unit price is rejected")
    void invalidPrice() {
        assertThrows(ValidationException.class, () -> products.addProduct("V009", "X", Category.VEGETABLES, BigDecimal.ZERO, 1));
        assertThrows(ValidationException.class, () -> products.addProduct("V009", "X", Category.VEGETABLES, new BigDecimal("-5"), 1));
    }

    @Test
    @DisplayName("TC-PRD-04 Negative stock quantity is rejected")
    void invalidStock() {
        assertThrows(ValidationException.class, () -> products.addProduct("V009", "X", Category.VEGETABLES, BigDecimal.TEN, -1));
    }

    @Test
    @DisplayName("TC-PRD-05 Missing name, missing category or badly formatted ID is rejected")
    void missingFields() {
        assertThrows(ValidationException.class, () -> products.addProduct("V009", " ", Category.VEGETABLES, BigDecimal.TEN, 1));
        assertThrows(ValidationException.class, () -> products.addProduct("V009", "X", null, BigDecimal.TEN, 1));
        assertThrows(ValidationException.class, () -> products.addProduct("V 9!", "X", Category.VEGETABLES, BigDecimal.TEN, 1));
    }

    @Test
    @DisplayName("TC-PRD-06 Update a product's details")
    void updateProduct() {
        products.updateProduct("V001", "Organic Carrots", Category.VEGETABLES, new BigDecimal("420.50"), 40);
        Product p = products.getProduct("V001");
        assertEquals("Organic Carrots", p.getName());
        assertEquals(0, new BigDecimal("420.50").compareTo(p.getUnitPrice()));
        assertEquals(40, p.getStockQuantity());
    }

    @Test
    @DisplayName("TC-PRD-07 An invalid update is rejected and leaves the product unchanged")
    void invalidUpdateChangesNothing() {
        assertThrows(ValidationException.class,
                () -> products.updateProduct("V001", "New Name", Category.DAIRY, new BigDecimal("-1"), 40));
        Product p = products.getProduct("V001");
        assertEquals("Carrots", p.getName());
        assertEquals(Category.VEGETABLES, p.getCategory());
    }

    @Test
    @DisplayName("TC-PRD-08 Remove a product; removing an unknown product is rejected")
    void removeProduct() {
        products.removeProduct("F002");
        assertTrue(products.findById("F002").isEmpty());
        assertThrows(ValidationException.class, () -> products.removeProduct("F002"));
    }

    // ---------- Inventory ----------

    @Test
    @DisplayName("TC-STK-01 Stock status follows quantity: 0 Out, 1-10 Low, 11+ In Stock")
    void stockStatusBoundaries() {
        products.updateStock("V001", 0);
        assertEquals(StockStatus.OUT_OF_STOCK, products.getProduct("V001").getStockStatus());
        products.updateStock("V001", 1);
        assertEquals(StockStatus.LOW_STOCK, products.getProduct("V001").getStockStatus());
        products.updateStock("V001", 10);
        assertEquals(StockStatus.LOW_STOCK, products.getProduct("V001").getStockStatus());
        products.updateStock("V001", 11);
        assertEquals(StockStatus.IN_STOCK, products.getProduct("V001").getStockStatus());
    }

    @Test
    @DisplayName("TC-STK-02 Negative stock update is rejected")
    void negativeStockUpdate() {
        assertThrows(ValidationException.class, () -> products.updateStock("V001", -3));
        assertEquals(50, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-STK-03 Low-stock and out-of-stock products can be listed")
    void stockReports() {
        assertEquals(List.of("H001"), ids(products.findByStatus(StockStatus.LOW_STOCK)));
        assertEquals(List.of("F001"), ids(products.findByStatus(StockStatus.OUT_OF_STOCK)));
    }

    @Test
    @DisplayName("TC-STK-04 Inventory grouped by category contains every category")
    void inventoryByCategory() {
        var grouped = products.inventoryByCategory();
        assertEquals(4, grouped.size());
        assertEquals(List.of("F001", "F002"), ids(grouped.get(Category.FRUITS)));
        assertEquals(List.of("D001"), ids(grouped.get(Category.DAIRY)));
    }

    // ---------- Search, filter, sort ----------

    @Test
    @DisplayName("TC-SRC-01 Search by product name is case-insensitive and matches part of the name")
    void searchByName() {
        assertEquals(List.of("D001"), ids(products.search("MILK", products.findAll())));
        assertEquals(List.of("F001", "F002"), ids(products.search("es", products.filterByCategory(products.findAll(), Category.FRUITS))));
    }

    @Test
    @DisplayName("TC-SRC-02 Search by product ID finds exact and prefix matches")
    void searchById() {
        assertEquals(List.of("D001"), ids(products.search("d001", products.findAll())));
        assertEquals(List.of("F001", "F002"), ids(products.search("F0", products.findAll())));
    }

    @Test
    @DisplayName("TC-SRC-03 Search with no match returns an empty list")
    void searchNoMatch() {
        assertTrue(products.search("chocolate", products.findAll()).isEmpty());
    }

    @Test
    @DisplayName("TC-SRC-04 Filter by category returns only that category")
    void filterByCategory() {
        assertTrue(products.filterByCategory(products.findAll(), Category.FRUITS).stream()
                .allMatch(p -> p.getCategory() == Category.FRUITS));
        assertEquals(5, products.filterByCategory(products.findAll(), null).size());
    }

    @Test
    @DisplayName("TC-SRC-05 Sort by price, name and stock")
    void sorting() {
        assertEquals(List.of("F001", "V001", "H001", "F002", "D001"), ids(products.sort(products.findAll(), ProductSortOption.PRICE_LOW_HIGH)));
        assertEquals(List.of("V001", "H001", "D001", "F001", "F002"), ids(products.sort(products.findAll(), ProductSortOption.NAME)));
        assertEquals(List.of("F001", "H001", "D001", "F002", "V001"), ids(products.sort(products.findAll(), ProductSortOption.STOCK_LOW_HIGH)));
    }

    @Test
    @DisplayName("TC-PRD-09 A price that rounds to zero is rejected (boundary)")
    void priceRoundingToZero() {
        assertThrows(com.freshmart.exception.ValidationException.class,
                () -> products.addProduct("V009", "Leeks", Category.VEGETABLES, new java.math.BigDecimal("0.004"), 5));
        assertEquals(5, products.count());
    }
}
