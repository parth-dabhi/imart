package com.imart.orderservice.kafka.event;

// Published to Kafka → Delivery Service picks it up to assign a rider
public record DeliveryAssignEvent(
        String orderId,
        String userId,
        String darkStoreId
) {}
