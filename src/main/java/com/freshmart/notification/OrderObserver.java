package com.freshmart.notification;

import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;

/** OBSERVER pattern: implemented by anything that reacts when an order's status changes. */
public interface OrderObserver {

    /**
     * @param order    the order, already in its new status
     * @param previous the status before the change, or null when the order has just been placed
     */
    void orderStatusChanged(Order order, OrderStatus previous);
}
