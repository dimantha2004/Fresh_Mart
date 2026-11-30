package com.freshmart.notification;

import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;

/** Observer pattern: observer. */
public interface OrderObserver {

    void orderStatusChanged(Order order, OrderStatus previous);
}
