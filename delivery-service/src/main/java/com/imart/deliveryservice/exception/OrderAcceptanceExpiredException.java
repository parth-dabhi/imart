package com.imart.deliveryservice.exception;

public class OrderAcceptanceExpiredException extends RuntimeException {
    public OrderAcceptanceExpiredException(String orderId) {
        super("Acceptance window expired for orderId: " + orderId);
    }
}
