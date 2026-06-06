package com.imart.deliveryservice.kafka.event;

// Consumed from Order Service — triggers rider assignment
public record DeliveryAssignEvent(
        String orderId,
        String userId,
        String darkStoreId
) {}
