package com.imart.deliveryservice.exception;

public class InvalidStateTransitionException extends RuntimeException {
    public InvalidStateTransitionException(String from, String to) {
        super("Invalid state transition: " + from + " → " + to);
    }
}
