package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.exception.InsufficientStockException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.ShoppingCart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static com.freshmart.TestFixture.TOMORROW;
import static com.freshmart.TestFixture.items;
import static org.junit.jupiter.api.Assertions.*;

class CartAndAdminTest {
    @TempDir Path dir;
    private TestFixture f;
    private final ShoppingCart cart = new ShoppingCart();

    @BeforeEach
    void setUp() {
        f = TestFixture.withProducts(dir);
    }

    private void addToCart(String productId, int quantity) {
        cart.add(f.services.products().getProduct(productId), quantity);
    }

    @Test
    @DisplayName("TC-AUTH-02 Administrator login accepts the right password only")
    void administratorLogin() {
        f.db.data().administrators().save(new com.freshmart.model.Administrator("admin", "Test Admin", "Admin@123"));
        AuthService auth = f.services.auth();
        assertEquals("admin", auth.loginAdministrator("admin", "Admin@123").getLoginId());
        assertThrows(ValidationException.class, () -> auth.loginAdministrator("admin", "Wrong@123"));
        assertThrows(ValidationException.class, () -> auth.loginAdministrator("nobody", "Admin@123"));
    }

    @Test
    @DisplayName("TC-CART-01 Cart quantity can be increased and decreased")
    void changeQuantity() {
        addToCart("V001", 3);
        cart.setQuantity(f.services.products().getProduct("V001"), 8);
        assertEquals(Map.of("V001", 8), cart.toQuantities());
        cart.setQuantity(f.services.products().getProduct("V001"), 2);
        assertEquals(Map.of("V001", 2), cart.toQuantities());
    }

    @Test
    @DisplayName("TC-CART-02 Cart rejects zero and more than the stock, keeping the old quantity")
    void quantityLimits() {
        addToCart("V001", 3);
        var carrots = f.services.products().getProduct("V001");
        assertThrows(ValidationException.class, () -> cart.setQuantity(carrots, 0));
        assertThrows(InsufficientStockException.class, () -> cart.setQuantity(carrots, 51));
        assertEquals(Map.of("V001", 3), cart.toQuantities());
        cart.setQuantity(carrots, 50); // boundary: all of the stock
        assertEquals(50, cart.getItemCount());
    }

    @Test
    @DisplayName("TC-CART-03 Removing items leaves the others, then an empty cart")
    void removeLines() {
        addToCart("V001", 3);
        addToCart("D001", 2);
        cart.remove("V001");
        assertEquals(Map.of("D001", 2), cart.toQuantities());
        cart.remove("D001");
        assertTrue(cart.isEmpty());
    }

    @Test
    @DisplayName("TC-IMG-04 Removing a product image keeps the product")
    void removeImageOnly() throws IOException {
        Path source = Files.write(dir.resolve("carrot.png"), new byte[] {1, 2, 3});
        ProductService products = f.services.products();
        products.setImage("V001", source);
        Path saved = f.services.images().resolve(products.getProduct("V001").getImagePath()).orElseThrow();
        assertTrue(Files.exists(saved));

        products.removeImage("V001");
        assertNull(products.getProduct("V001").getImagePath());
        assertFalse(Files.exists(saved));
        assertEquals(50, f.stockOf("V001"));
    }

    @Test
    @DisplayName("TC-ORD-19 Administrator cancels an eligible order and the stock returns")
    void administratorCancel() {
        Order order = f.services.orders().placeOrder(f.registerNimal(), items("V001", 3), TOMORROW, DeliverySlot.MORNING);
        f.services.orders().advanceStatus(order.getOrderId()); // Confirmed
        assertEquals(47, f.stockOf("V001"));
        f.services.orders().cancelOrder(order.getOrderId());
        assertEquals(OrderStatus.CANCELLED, f.services.orders().getOrder(order.getOrderId()).getStatus());
        assertEquals(50, f.stockOf("V001"));
    }
}
