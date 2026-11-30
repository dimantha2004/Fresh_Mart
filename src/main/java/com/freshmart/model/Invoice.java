package com.freshmart.model;

import com.freshmart.repository.Identifiable;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record Invoice(String invoiceNumber, String orderId, LocalDateTime issuedAt,
                      String customerNic, String customerName, String contactNumber,
                      String deliveryAddress, String email,
                      LocalDate deliveryDate, DeliverySlot deliverySlot,
                      List<OrderItem> items, Bill bill) implements Identifiable, Serializable {

    public Invoice {
        items = List.copyOf(items);
    }

    @Override
    public String getId() { return orderId; }

    public static Invoice issue(String invoiceNumber, Order order, Customer customer) {
        return new Invoice(invoiceNumber, order.getOrderId(), order.getOrderDate(),
                customer.getNic(), customer.getFullName(), customer.getContactNumber(),
                customer.getDeliveryAddress(), customer.getEmail(),
                order.getDeliveryDate(), order.getDeliverySlot(), order.getItems(), order.getBill());
    }
}
