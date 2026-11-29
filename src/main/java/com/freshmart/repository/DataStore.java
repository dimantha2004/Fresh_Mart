package com.freshmart.repository;

import java.util.List;
import java.util.ArrayList;
import com.freshmart.notification.Notification;
import com.freshmart.model.Administrator;
import com.freshmart.model.Customer;
import com.freshmart.model.Invoice;
import com.freshmart.model.Order;
import com.freshmart.model.Product;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/** Everything the application persists, saved and loaded as a single object graph. */
public class DataStore implements Serializable {
    private static final long serialVersionUID = 2L;

    private final Repository<Product> products = new Repository<>();
    private final Repository<Customer> customers = new Repository<>();
    private final Repository<Administrator> administrators = new Repository<>();
    private final Repository<Order> orders = new Repository<>();
    private final Repository<Invoice> invoices = new Repository<>(); // keyed by order ID (one invoice per order)

    /** Secondary index email -> NIC: O(1) login lookup and email uniqueness check. */
    private final Map<String, String> customerNicByEmail = new HashMap<>();

    private final List<Notification> notifications = new ArrayList<>(); // oldest first
    private int lastOrderNumber;
    private int lastInvoiceNumber;

    public Repository<Product> products() { return products; }
    public Repository<Customer> customers() { return customers; }
    public Repository<Administrator> administrators() { return administrators; }
    public Repository<Order> orders() { return orders; }
    public Repository<Invoice> invoices() { return invoices; }
    public Map<String, String> customerNicByEmail() { return customerNicByEmail; }

    public List<Notification> notifications() { return notifications; }

    public int lastOrderNumber() { return lastOrderNumber; }

    public int lastInvoiceNumber() { return lastInvoiceNumber; }

    void restoreCounter(String name, int value) {
        if (name.equals("order")) lastOrderNumber = value;
        else lastInvoiceNumber = value;
    }

    public String nextOrderId() { return String.format("ORD-%06d", ++lastOrderNumber); }
    public String nextInvoiceNumber() { return String.format("INV-%06d", ++lastInvoiceNumber); }
}
