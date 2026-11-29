package com.freshmart.repository;

import com.freshmart.model.Administrator;
import com.freshmart.model.Bill;
import com.freshmart.model.Category;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Invoice;
import com.freshmart.model.Order;
import com.freshmart.model.OrderItem;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.Product;
import com.freshmart.model.StockStatus;
import com.freshmart.model.state.OrderState;
import com.freshmart.notification.Notification;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the data in MySQL tables (see db/schema.sql). All values are passed as prepared-statement
 * parameters, and each save is one transaction.
 */
public class MySqlStorage implements DataStorage {
    /** Child tables first, so foreign keys are respected when rows are cleared. */
    private static final String[] TABLES = {"notifications", "invoices", "bill_charges", "order_items", "orders",
            "products", "customers", "administrators", "counters"};

    private final DatabaseConfig config;

    public MySqlStorage(DatabaseConfig config) {
        this.config = config;
        createTables();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(config.url(), config.user(), config.password());
    }

    private void createTables() {
        try (InputStream in = MySqlStorage.class.getResourceAsStream("/db/schema.sql");
             Connection c = connect(); Statement statement = c.createStatement()) {
            String script = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?m)^--.*$", "");
            for (String sql : script.split(";")) {
                if (!sql.isBlank()) statement.execute(sql);
            }
        } catch (SQLException | IOException e) {
            throw new StorageException("Could not connect to MySQL (" + config + "): " + e.getMessage(), e);
        }
    }

    // ---------- Loading ----------

    @FunctionalInterface
    private interface RowReader { void read(ResultSet row) throws SQLException; }

    private static void forEach(Connection c, String sql, RowReader reader) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet rows = s.executeQuery(sql)) {
            while (rows.next()) reader.read(rows);
        }
    }

    @Override
    public DataStore load() {
        DataStore data = new DataStore();
        try (Connection c = connect()) {
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setAutoCommit(false); // read every table from one consistent snapshot
            forEach(c, "SELECT * FROM administrators ORDER BY position", r -> data.administrators().save(
                    Administrator.restore(r.getString("username"), r.getString("full_name"), r.getString("password_hash"))));
            forEach(c, "SELECT * FROM customers ORDER BY position", r -> {
                Customer customer = Customer.restore(r.getString("nic"), r.getString("full_name"), r.getString("contact_number"),
                        r.getString("delivery_address"), r.getString("email"), r.getString("password_hash"));
                data.customers().save(customer);
                data.customerNicByEmail().put(customer.getEmail(), customer.getNic());
            });
            forEach(c, "SELECT * FROM products ORDER BY position", r -> {
                Product product = new Product(r.getString("product_id"), r.getString("name"),
                        Category.valueOf(r.getString("category")), r.getBigDecimal("unit_price"), r.getInt("stock_quantity"));
                String override = r.getString("status_override");
                if (override != null) product.setStockStatus(StockStatus.valueOf(override));
                product.setImagePath(r.getString("image_path"));
                data.products().save(product);
            });
            loadOrders(c, data);
            forEach(c, "SELECT * FROM notifications ORDER BY position", r -> data.notifications().add(new Notification(
                    r.getString("customer_nic"), r.getString("order_id"), OrderStatus.valueOf(r.getString("status")),
                    r.getString("message"), r.getObject("created_at", LocalDateTime.class))));
            forEach(c, "SELECT * FROM counters", r -> data.restoreCounter(r.getString("name"), r.getInt("value")));
            c.commit();
            return data;
        } catch (SQLException e) {
            throw new StorageException("Could not load data from MySQL: " + e.getMessage(), e);
        }
    }

    private static void loadOrders(Connection c, DataStore data) throws SQLException {
        Map<String, List<OrderItem>> items = new HashMap<>();
        forEach(c, "SELECT * FROM order_items ORDER BY order_id, line_no", r -> items
                .computeIfAbsent(r.getString("order_id"), id -> new ArrayList<>())
                .add(new OrderItem(r.getString("product_id"), r.getString("product_name"),
                        Category.valueOf(r.getString("category")), r.getBigDecimal("unit_price"), r.getInt("quantity"))));
        Map<String, List<Bill.CategoryCharge>> charges = new HashMap<>();
        forEach(c, "SELECT * FROM bill_charges", r -> charges
                .computeIfAbsent(r.getString("order_id"), id -> new ArrayList<>())
                .add(new Bill.CategoryCharge(Category.valueOf(r.getString("category")), r.getBigDecimal("subtotal"),
                        r.getBigDecimal("discount"), r.getBigDecimal("tax"),
                        r.getBigDecimal("discount_rate"), r.getBigDecimal("tax_rate"))));
        forEach(c, "SELECT * FROM orders ORDER BY position", r -> {
            String id = r.getString("order_id");
            List<Bill.CategoryCharge> breakdown = charges.getOrDefault(id, new ArrayList<>());
            breakdown.sort(java.util.Comparator.comparing(Bill.CategoryCharge::category));
            Bill bill = new Bill(r.getBigDecimal("product_total"), r.getBoolean("discount_applied"), breakdown,
                    r.getBigDecimal("discount_total"), r.getBigDecimal("delivery_fee"), r.getBigDecimal("tax_total"),
                    r.getBigDecimal("final_amount"));
            data.orders().save(Order.restore(id, r.getString("customer_nic"), items.get(id),
                    r.getObject("order_date", LocalDateTime.class), r.getObject("delivery_date", LocalDate.class),
                    DeliverySlot.valueOf(r.getString("delivery_slot")), bill,
                    OrderState.of(OrderStatus.valueOf(r.getString("status")))));
        });
        forEach(c, "SELECT * FROM invoices ORDER BY position", r -> {
            Order order = data.orders().findById(r.getString("order_id")).orElseThrow();
            data.invoices().save(new Invoice(r.getString("invoice_number"), order.getOrderId(),
                    r.getObject("issued_at", LocalDateTime.class), r.getString("customer_nic"), r.getString("customer_name"),
                    r.getString("contact_number"), r.getString("delivery_address"), r.getString("email"),
                    r.getObject("delivery_date", LocalDate.class), DeliverySlot.valueOf(r.getString("delivery_slot")),
                    order.getItems(), order.getBill()));
        });
    }

    // ---------- Saving ----------

    /*
     * ponytail: each save rewrites every row in one transaction. That is simple and correct for one
     * user and a small shop; switch to per-row updates before several users share the database.
     */
    @Override
    public void save(DataStore data) {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                writeAll(c, data);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new StorageException("Could not save to MySQL, the last change was undone: " + e.getMessage(), e);
        }
    }

    private static void writeAll(Connection c, DataStore data) throws SQLException {
        try (Statement s = c.createStatement()) {
            for (String table : TABLES) s.executeUpdate("DELETE FROM " + table);
        }
        List<Object[]> rows = new ArrayList<>();
        for (Administrator a : data.administrators().findAll()) {
            rows.add(new Object[] {a.getLoginId(), a.getFullName(), a.getPasswordHash(), rows.size()});
        }
        insert(c, "administrators (username, full_name, password_hash, position)", rows);

        for (Customer x : data.customers().findAll()) {
            rows.add(new Object[] {x.getNic(), x.getFullName(), x.getPasswordHash(), x.getContactNumber(),
                    x.getDeliveryAddress(), x.getEmail(), rows.size()});
        }
        insert(c, "customers (nic, full_name, password_hash, contact_number, delivery_address, email, position)", rows);

        for (Product p : data.products().findAll()) {
            rows.add(new Object[] {p.getProductId(), p.getName(), p.getCategory().name(), p.getUnitPrice(),
                    p.getStockQuantity(), p.getStatusOverride() == null ? null : p.getStatusOverride().name(),
                    p.getImagePath(), rows.size()});
        }
        insert(c, "products (product_id, name, category, unit_price, stock_quantity, status_override, image_path, position)", rows);

        List<Object[]> items = new ArrayList<>();
        List<Object[]> charges = new ArrayList<>();
        for (Order o : data.orders().findAll()) {
            Bill b = o.getBill();
            rows.add(new Object[] {o.getOrderId(), o.getCustomerNic(), o.getOrderDate(), o.getDeliveryDate(),
                    o.getDeliverySlot().name(), o.getStatus().name(), b.productTotal(), b.discountApplied(),
                    b.discountTotal(), b.deliveryFee(), b.taxTotal(), b.finalAmount(), rows.size()});
            int line = 0;
            for (OrderItem i : o.getItems()) {
                items.add(new Object[] {o.getOrderId(), line++, i.productId(), i.productName(), i.category().name(),
                        i.unitPrice(), i.quantity()});
            }
            for (Bill.CategoryCharge k : b.categoryCharges()) {
                charges.add(new Object[] {o.getOrderId(), k.category().name(), k.subtotal(), k.discount(), k.tax(),
                        k.discountRate(), k.taxRate()});
            }
        }
        insert(c, "orders (order_id, customer_nic, order_date, delivery_date, delivery_slot, status, product_total, "
                + "discount_applied, discount_total, delivery_fee, tax_total, final_amount, position)", rows);
        insert(c, "order_items (order_id, line_no, product_id, product_name, category, unit_price, quantity)", items);
        insert(c, "bill_charges (order_id, category, subtotal, discount, tax, discount_rate, tax_rate)", charges);

        for (Invoice v : data.invoices().findAll()) {
            rows.add(new Object[] {v.invoiceNumber(), v.orderId(), v.issuedAt(), v.customerNic(), v.customerName(),
                    v.contactNumber(), v.deliveryAddress(), v.email(), v.deliveryDate(), v.deliverySlot().name(), rows.size()});
        }
        insert(c, "invoices (invoice_number, order_id, issued_at, customer_nic, customer_name, contact_number, "
                + "delivery_address, email, delivery_date, delivery_slot, position)", rows);

        for (Notification n : data.notifications()) {
            rows.add(new Object[] {rows.size(), n.customerNic(), n.orderId(), n.status().name(), n.message(), n.createdAt()});
        }
        insert(c, "notifications (position, customer_nic, order_id, status, message, created_at)", rows);

        rows.add(new Object[] {"order", data.lastOrderNumber()});
        rows.add(new Object[] {"invoice", data.lastInvoiceNumber()});
        insert(c, "counters (name, value)", rows);
    }

    /** Batch insert of the rows, then clears the list so it can be reused. */
    private static void insert(Connection c, String tableAndColumns, List<Object[]> rows) throws SQLException {
        if (rows.isEmpty()) return;
        String marks = "?" + ", ?".repeat(rows.get(0).length - 1);
        try (PreparedStatement statement = c.prepareStatement("INSERT INTO " + tableAndColumns + " VALUES (" + marks + ")")) {
            for (Object[] row : rows) {
                for (int i = 0; i < row.length; i++) statement.setObject(i + 1, row[i]);
                statement.addBatch();
            }
            statement.executeBatch();
        }
        rows.clear();
    }
}
