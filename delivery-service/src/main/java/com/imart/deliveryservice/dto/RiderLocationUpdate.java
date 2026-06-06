package com.imart.deliveryservice.dto;

// Pushed via WebSocket to customer app for live tracking
public record RiderLocationUpdate(
        String orderId,
        String riderId,
        double latitude,
        double longitude
) {}
