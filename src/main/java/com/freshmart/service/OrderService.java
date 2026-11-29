package com.freshmart.service;

import com.freshmart.notification.OrderStatusPublisher;
import com.freshmart.pricing.PricingCatalogue;
import com.freshmart.model.state.PlacedState;
import com.freshmart.model.OrderBuilder;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Invoice;
import com.freshmart.model.Order;
import com.freshmart.model.OrderItem;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.Product;
import com.freshmart.repository.DataStore;
import com.freshmart.repository.Database;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;

/** Placing, cancelling and progressing delivery orders, with every order rule from the brief. */
public class OrderService {
    private final Database db;
    private final Clock clock; // injected so tests can fix "today" and check the same-day rule
    private final PricingCatalogue pricing;
    private final OrderStatusPublisher publisher;

    public OrderService(Database db, Clock clock, PricingCatalogue pricing, OrderStatusPublisher publisher) {
        this.db = db;
        this.clock = clock;
        this.pricing = pricing;
        this.publisher = publisher;
    }

    /** The pricing strategies in use, so the cart preview matches the final bill. */
    public PricingCatalogue pricing() { return pricing; }

    public LocalDate today() { return LocalDate.now(clock); }

    /** Earliest date a customer may choose: same-day delivery is not allowed. */
    public LocalDate earliestDeliveryDate() { return today().plusDays(1); }

    /**
     * Places an order. OrderBuilder checks every rule BEFORE any stock is touched, so a rejected
     * order changes nothing. Stock, order, invoice and notification are then committed together.
     *
     * @param quantities product ID -> quantity, in the order the customer added them
     */
    public Order placeOrder(Customer customer, Map<String, Integer> quantities, LocalDate deliveryDate, DeliverySlot slot) {
        OrderBuilder builder = new OrderBuilder(today(), pricing)
                .customer(customer)
                .deliveryDate(deliveryDate)
                .deliverySlot(slot)
                .initialState(new PlacedState());
        if (quantities != null) {
            quantities.forEach((productId, quantity) -> {
                Product product = db.data().products().findById(productId)
                        .orElseThrow(() -> new ValidationException("Product " + productId + " is no longer available."));
                builder.addProduct(product, quantity == null ? 0 : quantity);
            });
        }
        DataStore data = db.data();
        Order order = builder.build(data::nextOrderId, LocalDateTime.now(clock));

        for (OrderItem item : order.getItems()) {
            data.products().findById(item.productId()).orElseThrow().reduceStock(item.quantity());
        }
        data.orders().save(order);
        data.invoices().save(Invoice.issue(data.nextInvoiceNumber(), order, customer));
        notifyAndCommit(order, null);
        return order;
    }

    /** Customer cancellation: the order must belong to them. */
    public void cancelOrder(Customer customer, String orderId) {
        Order order = getOrder(orderId);
        if (!order.getCustomerNic().equals(customer.getNic())) throw new ValidationException("This order belongs to another customer.");
        cancel(order);
    }

    /** Administrator cancellation (e.g. on the customer's request by phone); same status rule applies. */
    public void cancelOrder(String orderId) { cancel(getOrder(orderId)); }

    /**
     * The order's state throws unless it can still be cancelled. Cancelled is a final state, so a
     * second cancel also fails and stock can never be restored twice.
     */
    private void cancel(Order order) {
        OrderStatus previous = order.getStatus();
        order.cancel();
        for (OrderItem item : order.getItems()) {
            // A product deleted from the catalogue since the order was placed has nothing to restore.
            db.data().products().findById(item.productId()).ifPresent(p -> p.restoreStock(item.quantity()));
        }
        notifyAndCommit(order, previous);
    }

    /** Notifies the observers and saves. If either step fails, the whole change is undone. */
    private void notifyAndCommit(Order order, OrderStatus previous) {
        try {
            publisher.publish(order, previous);
        } catch (RuntimeException failure) {
            db.rollback(failure);
            throw failure;
        }
        db.commit();
    }

    /** Moves an order one step along Placed -> Confirmed -> Preparing -> Out for Delivery -> Delivered. */
    public OrderStatus advanceStatus(String orderId) {
        return advance(getOrder(orderId));
    }

    private OrderStatus advance(Order order) {
        OrderStatus previous = order.getStatus();
        order.advance();
        notifyAndCommit(order, previous);
        return order.getStatus();
    }

    /**
     * Orders awaiting confirmation (Placed) as a FIFO queue, oldest first (the repository keeps insertion order, which is
     * chronological). The administrator confirms orders in the order customers placed them.
     */
    public Queue<Order> pendingQueue() {
        Queue<Order> queue = new ArrayDeque<>();
        for (Order order : db.data().orders().findAll()) {
            if (order.getStatus() == OrderStatus.PLACED) queue.add(order);
        }
        return queue;
    }

    /** Confirms the oldest pending order, or returns empty when nothing is waiting. */
    public Optional<Order> confirmNextPending() {
        Order next = pendingQueue().poll();
        if (next == null) return Optional.empty();
        advance(next);
        return Optional.of(next);
    }

    public Order getOrder(String orderId) {
        return db.data().orders().findById(orderId)
                .orElseThrow(() -> new ValidationException("Order " + orderId + " was not found."));
    }

    public Invoice getInvoice(String orderId) {
        return db.data().invoices().findById(orderId)
                .orElseThrow(() -> new ValidationException("No invoice found for order " + orderId + "."));
    }

    /** A customer's order history, newest first. */
    public List<Order> ordersFor(Customer customer) {
        List<Order> result = new ArrayList<>();
        for (Order order : db.data().orders().findAll()) {
            if (order.getCustomerNic().equals(customer.getNic())) result.add(order);
        }
        result.sort(Comparator.comparing(Order::getOrderDate).reversed());
        return result;
    }

    /** All orders newest first, optionally only one status (null = all). */
    public List<Order> findOrders(OrderStatus status) {
        List<Order> result = new ArrayList<>();
        for (Order order : db.data().orders().findAll()) {
            if (status == null || order.getStatus() == status) result.add(order);
        }
        result.sort(Comparator.comparing(Order::getOrderDate).reversed());
        return result;
    }

    public long countByStatus(OrderStatus status) { return findOrders(status).size(); }

    public int count() { return db.data().orders().count(); }

    public Optional<Customer> customerOf(Order order) { return db.data().customers().findById(order.getCustomerNic()); }
}
