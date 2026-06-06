package com.imart.userservice.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.time.OffsetDateTime;
import java.util.stream.Collectors;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleResourceNotFoundException(ResourceNotFoundException exception, WebRequest webRequest) {
        log.warn("Resource not found exception occurred: {}", exception.getMessage());
        log.debug("Exception details - Request Path: {}", webRequest.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), exception.getMessage(), webRequest.getDescription(false));
        log.debug("Returning NOT_FOUND response with error details");
        return new ResponseEntity<>(errorDetails, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception, WebRequest webRequest) {
        log.warn("Method argument validation exception occurred");
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.debug("Validation errors: {}", message);
        log.debug("Exception details - Request Path: {}", webRequest.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), message, webRequest.getDescription(false));
        log.debug("Returning BAD_REQUEST response with validation error details");
        return new ResponseEntity<>(errorDetails, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleGlobalException(Exception exception, WebRequest webRequest) {
        log.error("Unexpected exception occurred: {}", exception.getMessage(), exception);
        log.debug("Exception type: {}", exception.getClass().getName());
        log.debug("Request Path: {}", webRequest.getDescription(false));
        ErrorDetails errorDetails = new ErrorDetails(OffsetDateTime.now(), exception.getMessage(), webRequest.getDescription(false));
        log.debug("Returning INTERNAL_SERVER_ERROR response with error details");
        return new ResponseEntity<>(errorDetails, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
