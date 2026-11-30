package com.freshmart.model;

public enum OrderStatus {
    PLACED("Placed"),
    CONFIRMED("Confirmed"),
    PREPARING("Preparing"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    private final String displayName;

    OrderStatus(String displayName) { this.displayName = displayName; }

    @Override
    public String toString() { return displayName; }
}
