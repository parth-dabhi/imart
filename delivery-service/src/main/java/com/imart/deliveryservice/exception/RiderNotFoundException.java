package com.imart.deliveryservice.exception;

public class RiderNotFoundException extends RuntimeException {
    public RiderNotFoundException(String id) {
        super("Rider not found: " + id);
    }
}
