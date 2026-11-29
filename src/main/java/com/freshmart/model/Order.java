package com.freshmart.model;

import com.freshmart.model.state.OrderState;
import com.freshmart.repository.Identifiable;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A delivery order. It can only be created by {@link OrderBuilder}, which validates the order rules
 * first. An Order owns its OrderItems (composition). Its lifecycle is delegated to an
 * {@link OrderState} (State pattern), so an order can never jump to an invalid status.
 */
public class Order implements Identifiable, Serializable {
    private static final long serialVersionUID = 2L;

    private final String orderId;
    private final String customerNic;
    private final List<OrderItem> items;
    private final LocalDateTime orderDate;
    private final LocalDate deliveryDate;
    private final DeliverySlot deliverySlot;
    private final Bill bill;
    private OrderState state;

    /** Package-private: only OrderBuilder may call this. */
    Order(String orderId, String customerNic, List<OrderItem> items, LocalDateTime orderDate,
          LocalDate deliveryDate, DeliverySlot deliverySlot, Bill bill, OrderState initialState) {
        this.orderId = orderId;
        this.customerNic = customerNic;
        this.items = List.copyOf(items);
        this.orderDate = orderDate;
        this.deliveryDate = deliveryDate;
        this.deliverySlot = deliverySlot;
        this.bill = bill;
        this.state = initialState;
    }

    /** Rebuilds a saved order. Used by the storage layer only; new orders come from OrderBuilder. */
    public static Order restore(String orderId, String customerNic, List<OrderItem> items, LocalDateTime orderDate,
                                LocalDate deliveryDate, DeliverySlot deliverySlot, Bill bill, OrderState state) {
        return new Order(orderId, customerNic, items, orderDate, deliveryDate, deliverySlot, bill, state);
    }

    /** Moves to the next stage; the current state throws if there is none. */
    public void advance() { state = state.next(); }

    /** Cancels the order; the current state throws if cancellation is no longer allowed. */
    public void cancel() { state = state.cancel(); }

    public boolean canCancel() { return state.canCancel(); }

    /** True until the order is delivered or cancelled. */
    public boolean isActive() { return state.nextStatus().isPresent(); }

    public OrderState getState() { return state; }

    public OrderStatus getStatus() { return state.status(); }

    @Override
    public String getId() { return orderId; }

    public String getOrderId() { return orderId; }

    public String getCustomerNic() { return customerNic; }

    public List<OrderItem> getItems() { return items; }

    public LocalDateTime getOrderDate() { return orderDate; }

    public LocalDate getDeliveryDate() { return deliveryDate; }

    public DeliverySlot getDeliverySlot() { return deliverySlot; }

    public Bill getBill() { return bill; }

    public int getTotalUnits() {
        return items.stream().mapToInt(OrderItem::quantity).sum();
    }
}
