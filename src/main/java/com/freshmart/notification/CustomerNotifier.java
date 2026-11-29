package com.freshmart.notification;

import com.freshmart.model.Customer;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.repository.Database;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * OBSERVER pattern: the concrete observer. It adds an in-app notification for the order's
 * customer. The order service saves it in the same commit as the status change.
 */
public class CustomerNotifier implements OrderObserver {
    private final Database db;
    private final Clock clock;

    public CustomerNotifier(Database db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    @Override
    public void orderStatusChanged(Order order, OrderStatus previous) {
        String message = previous == null
                ? "Your order " + order.getOrderId() + " has been placed."
                : "Your order " + order.getOrderId() + " changed from " + previous + " to " + order.getStatus() + ".";
        db.data().notifications().add(new Notification(order.getCustomerNic(), order.getOrderId(),
                order.getStatus(), message, LocalDateTime.now(clock)));
    }

    /** A customer's notifications, newest first. */
    public List<Notification> notificationsFor(Customer customer) {
        List<Notification> result = new ArrayList<>();
        for (Notification n : db.data().notifications()) {
            if (n.customerNic().equals(customer.getNic())) result.add(n);
        }
        Collections.reverse(result);
        return result;
    }
}
