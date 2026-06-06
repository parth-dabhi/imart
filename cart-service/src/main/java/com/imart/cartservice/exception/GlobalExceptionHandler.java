package com.imart.cartservice.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import java.time.OffsetDateTime;
import java.util.stream.Collectors;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CartNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleCartNotFound(CartNotFoundException ex, WebRequest req) {
        log.warn("CartNotFoundException caught - Message: {}, RequestDescription: {}", 
                ex.getMessage(), req.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorDetails);
    }

    @ExceptionHandler(CartEmptyException.class)
    public ResponseEntity<ErrorDetails> handleCartEmpty(CartEmptyException ex, WebRequest req) {
        log.warn("CartEmptyException caught - Message: {}, RequestDescription: {}", 
                ex.getMessage(), req.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(OutOfStockException.class)
    public ResponseEntity<ErrorDetails> handleOutOfStock(OutOfStockException ex, WebRequest req) {
        log.warn("OutOfStockException caught - Message: {}, RequestDescription: {}", 
                ex.getMessage(), req.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorDetails);
    }

    @ExceptionHandler(CartConflictException.class)
    public ResponseEntity<ErrorDetails> handleCartConflict(CartConflictException ex, WebRequest req) {
        log.warn("CartConflictException caught - Message: {}, RequestDescription: {}", 
                ex.getMessage(), req.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorDetails);
    }

    @ExceptionHandler(CartConcurrentModificationException.class)
    public ResponseEntity<ErrorDetails> handleConcurrent(CartConcurrentModificationException ex, WebRequest req) {
        log.warn("CartConcurrentModificationException caught - Message: {}, RequestDescription: {}", 
                ex.getMessage(), req.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorDetails);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> handleValidation(MethodArgumentNotValidException ex, WebRequest req) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        
        log.warn("Validation exception caught - ValidationErrors: {}, RequestDescription: {}", 
                message, req.getDescription(false));
        
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), message, req.getDescription(false));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleGeneral(Exception ex, WebRequest req) {
        log.error("Unexpected exception caught - Type: {}, Message: {}, RequestDescription: {}", 
                ex.getClass().getName(), ex.getMessage(), req.getDescription(false), ex);
        
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), ex.getMessage(), req.getDescription(false));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorDetails);
    }
}
