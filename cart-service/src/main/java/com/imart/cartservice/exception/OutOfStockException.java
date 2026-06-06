package com.imart.cartservice.exception;

public class OutOfStockException extends RuntimeException {
    public OutOfStockException(String productId) {
        super("Product is out of stock: " + productId);
    }
}

