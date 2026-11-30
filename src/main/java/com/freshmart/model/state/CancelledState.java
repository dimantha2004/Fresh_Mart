package com.freshmart.model.state;

import com.freshmart.model.OrderStatus;

public record CancelledState() implements OrderState {
    @Override
    public OrderStatus status() { return OrderStatus.CANCELLED; }
}
