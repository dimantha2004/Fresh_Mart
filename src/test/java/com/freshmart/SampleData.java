package com.freshmart;

import java.io.UncheckedIOException;
import java.io.InputStream;
import java.io.IOException;
import com.freshmart.model.Administrator;
import com.freshmart.model.Category;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Order;
import com.freshmart.repository.Database;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Demo data for ScreenshotTour only. The application itself shows just what is in the database. */
public final class SampleData {
    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_PASSWORD = "Admin@123";
    public static final String CUSTOMER_EMAIL = "nimal@example.com";
    public static final String CUSTOMER_PASSWORD = "Customer@123";

    private SampleData() { }

    public static void seed(Database db, Services services) {
        db.data().administrators().save(new Administrator(ADMIN_USERNAME, "FreshMart Administrator", ADMIN_PASSWORD));
        db.commit();

        Object[][] products = {
                {"V001", "Carrots (1kg)", Category.VEGETABLES, "380.00", 120},
                {"V002", "Leeks (500g)", Category.VEGETABLES, "240.00", 80},
                {"V003", "Tomatoes (1kg)", Category.VEGETABLES, "450.00", 60},
                {"V004", "Green Beans (500g)", Category.VEGETABLES, "320.00", 8},
                {"V005", "Potatoes (1kg)", Category.VEGETABLES, "290.00", 150},
                {"V006", "Red Onions (1kg)", Category.VEGETABLES, "420.00", 0},
                {"F001", "Bananas - Ambul (1kg)", Category.FRUITS, "360.00", 90},
                {"F002", "Papaya (1 unit)", Category.FRUITS, "550.00", 40},
                {"F003", "Pineapple (1 unit)", Category.FRUITS, "480.00", 35},
                {"F004", "Mango - TJC (1kg)", Category.FRUITS, "950.00", 6},
                {"F005", "Red Apples (1kg)", Category.FRUITS, "1400.00", 50},
                {"F006", "Oranges (1kg)", Category.FRUITS, "1200.00", 0},
                {"D001", "Fresh Milk (1L)", Category.DAIRY, "520.00", 100},
                {"D002", "Set Yoghurt (80g x 4)", Category.DAIRY, "360.00", 70},
                {"D003", "Cheddar Cheese (200g)", Category.DAIRY, "1350.00", 25},
                {"D004", "Salted Butter (200g)", Category.DAIRY, "1100.00", 9},
                {"D005", "Curd (1L clay pot)", Category.DAIRY, "850.00", 30},
                {"D006", "Milk Powder (400g)", Category.DAIRY, "1150.00", 60},
                {"H001", "Laundry Detergent (1kg)", Category.HOUSEHOLD_ESSENTIALS, "950.00", 45},
                {"H002", "Dishwash Liquid (500ml)", Category.HOUSEHOLD_ESSENTIALS, "420.00", 70},
                {"H003", "Toilet Tissue (10 rolls)", Category.HOUSEHOLD_ESSENTIALS, "1600.00", 30},
                {"H004", "Floor Cleaner (1L)", Category.HOUSEHOLD_ESSENTIALS, "780.00", 5},
                {"H005", "Bath Soap (4 pack)", Category.HOUSEHOLD_ESSENTIALS, "640.00", 55},
                {"H006", "Garbage Bags (30 pack)", Category.HOUSEHOLD_ESSENTIALS, "560.00", 0},
        };
        for (Object[] p : products) {
            services.products().addProduct((String) p[0], (String) p[1], (Category) p[2], new BigDecimal((String) p[3]), (Integer) p[4]);
            addSamplePhoto(db, services, (String) p[0]);
        }
        db.commit();

        Customer nimal = services.customers().register("200012345678", "Nimal Perera", "0771234567",
                "12 Galle Road, Colombo 03", CUSTOMER_EMAIL, CUSTOMER_PASSWORD);
        Customer kavindi = services.customers().register("199512345V", "Kavindi Silva", "0719876543",
                "45 Temple Road, Kandy", "kavindi@example.com", "Customer@123");

        LocalDate tomorrow = services.orders().earliestDeliveryDate();
        // A mixed order above LKR 10,000, so the discount applies.
        services.orders().placeOrder(nimal, quantities("V001", 5, "V003", 4, "F005", 3, "F002", 4), tomorrow, DeliverySlot.MORNING);
        // A dairy order that is already out for delivery, so it can no longer be cancelled.
        Order dairy = services.orders().placeOrder(nimal, quantities("D001", 4, "D003", 1), tomorrow, DeliverySlot.EVENING);
        for (int i = 0; i < 3; i++) services.orders().advanceStatus(dairy.getOrderId());
        services.orders().placeOrder(kavindi, quantities("H001", 2, "H003", 2, "H005", 1), tomorrow.plusDays(1), DeliverySlot.AFTERNOON);
    }

    /** Copies the photo that ships with the application into the image folder and records its path. */
    private static void addSamplePhoto(Database db, Services services, String productId) {
        for (String extension : new String[] {"jpg", "png"}) {
            try (InputStream photo = SampleData.class.getResourceAsStream("/images/products/" + productId + "." + extension)) {
                if (photo == null) continue;
                String path = services.images().save(productId, photo, extension);
                db.data().products().findById(productId).orElseThrow().setImagePath(path);
                return;
            } catch (IOException e) {
                throw new UncheckedIOException("Could not copy the sample photo for " + productId, e);
            }
        }
    }

    private static Map<String, Integer> quantities(Object... idQuantityPairs) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < idQuantityPairs.length; i += 2) map.put((String) idQuantityPairs[i], (Integer) idQuantityPairs[i + 1]);
        return map;
    }
}
