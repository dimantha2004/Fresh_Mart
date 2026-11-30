package com.freshmart.model.state;

import com.freshmart.exception.ValidationException;
import com.freshmart.model.OrderStatus;

import java.io.Serializable;
import java.util.Optional;

/** State pattern: each state allows only its own transitions. */
public interface OrderState extends Serializable {

    static OrderState of(OrderStatus status) {
        return switch (status) {
            case PLACED -> new PlacedState();
            case CONFIRMED -> new ConfirmedState();
            case PREPARING -> new PreparingState();
            case OUT_FOR_DELIVERY -> new OutForDeliveryState();
            case DELIVERED -> new DeliveredState();
            case CANCELLED -> new CancelledState();
        };
    }

    OrderStatus status();

    default Optional<OrderStatus> nextStatus() { return Optional.empty(); }

    default OrderState next() {
        throw new ValidationException("An order that is " + status() + " cannot move forward.");
    }

    default boolean canCancel() { return false; }

    default OrderState cancel() {
        throw new ValidationException("An order that is " + status() + " cannot be cancelled.");
    }
}
