package com.imart.deliveryservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.time.OffsetDateTime;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RiderNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleRiderNotFound(RiderNotFoundException ex, WebRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false)));
    }

    @ExceptionHandler(DeliveryNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleDeliveryNotFound(DeliveryNotFoundException ex, WebRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false)));
    }

    @ExceptionHandler(NoRiderAvailableException.class)
    public ResponseEntity<ErrorDetails> handleNoRider(NoRiderAvailableException ex, WebRequest req) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false)));
    }

    @ExceptionHandler(InvalidStateTransitionException.class)
    public ResponseEntity<ErrorDetails> handleInvalidState(InvalidStateTransitionException ex, WebRequest req) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false)));
    }

    @ExceptionHandler(OrderAcceptanceExpiredException.class)
    public ResponseEntity<ErrorDetails> handleExpired(OrderAcceptanceExpiredException ex, WebRequest req) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false)));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> handleValidation(MethodArgumentNotValidException ex, WebRequest req) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorDetails(OffsetDateTime.now(), message, req.getDescription(false)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleGeneral(Exception ex, WebRequest req) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false)));
    }
}
