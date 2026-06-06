package com.imart.deliveryservice.exception;

public class NoRiderAvailableException extends RuntimeException {
    public NoRiderAvailableException(String darkStoreId) {
        super("No available rider found for darkStoreId: " + darkStoreId);
    }
}
