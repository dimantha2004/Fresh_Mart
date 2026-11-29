package com.freshmart.model;

import com.freshmart.repository.Identifiable;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * An invoice issued when an order is placed. Customer details are copied at issue time, and the
 * items and bill come from the order's own snapshot, so the invoice never changes afterwards.
 */
public record Invoice(String invoiceNumber, String orderId, LocalDateTime issuedAt,
                      String customerNic, String customerName, String contactNumber,
                      String deliveryAddress, String email,
                      LocalDate deliveryDate, DeliverySlot deliverySlot,
                      List<OrderItem> items, Bill bill) implements Identifiable, Serializable {

    public Invoice {
        items = List.copyOf(items);
    }

    /** Stored under the order ID: there is exactly one invoice per order. */
    @Override
    public String getId() { return orderId; }

    public static Invoice issue(String invoiceNumber, Order order, Customer customer) {
        return new Invoice(invoiceNumber, order.getOrderId(), order.getOrderDate(),
                customer.getNic(), customer.getFullName(), customer.getContactNumber(),
                customer.getDeliveryAddress(), customer.getEmail(),
                order.getDeliveryDate(), order.getDeliverySlot(), order.getItems(), order.getBill());
    }
}
