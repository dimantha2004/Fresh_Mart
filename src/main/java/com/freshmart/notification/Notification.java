package com.freshmart.notification;

import com.freshmart.model.OrderStatus;

import java.io.Serializable;
import java.time.LocalDateTime;

public record Notification(String customerNic, String orderId, OrderStatus status, String message,
                           LocalDateTime createdAt) implements Serializable { }
