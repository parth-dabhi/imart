package com.imart.deliveryservice.kafka.event;

// Published to Kafka → Order Service consumes → signals Temporal workflow
public record DeliveryCompletedEvent(
        String orderId,
        String riderId
) {}
