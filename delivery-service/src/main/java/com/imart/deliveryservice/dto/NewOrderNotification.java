package com.imart.deliveryservice.dto;

// Pushed via WebSocket to rider app when a new order is assigned
public record NewOrderNotification(
        String orderId,
        String darkStoreId,
        int timeoutSeconds,             // 60 — countdown for rider to accept
        int attemptNumber               // which FIFO attempt this is
) {}
