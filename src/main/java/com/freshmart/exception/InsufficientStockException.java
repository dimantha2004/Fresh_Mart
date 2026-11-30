package com.freshmart.exception;

public class InsufficientStockException extends ValidationException {
    public InsufficientStockException(String productName, int requested, int available) {
        super("Not enough stock for " + productName + ": requested " + requested + ", available " + available + ".");
    }
}
