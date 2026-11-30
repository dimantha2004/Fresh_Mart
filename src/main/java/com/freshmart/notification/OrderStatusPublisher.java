package com.freshmart.notification;

import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Observer pattern: subject. */
public class OrderStatusPublisher {
    private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();

    public void subscribe(OrderObserver observer) { observers.add(observer); }

    public void unsubscribe(OrderObserver observer) { observers.remove(observer); }

    public void publish(Order order, OrderStatus previous) {
        for (OrderObserver observer : observers) observer.orderStatusChanged(order, previous);
    }
}
