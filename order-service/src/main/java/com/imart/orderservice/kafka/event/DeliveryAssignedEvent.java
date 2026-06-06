package com.imart.orderservice.kafka.event;

// Consumed from delivery.accepted Kafka topic → signals Temporal workflow
public record DeliveryAssignedEvent(
        String orderId,
        String riderId,
        String riderName,
        String riderPhone
) {}
