package com.imart.orderservice.kafka.event;

// Consumed from delivery.completed Kafka topic → signals Temporal workflow
public record DeliveryCompletedEvent(
        String orderId,
        String riderId
) {}
