package com.imart.orderservice.kafka.event;

// Consumed from delivery.failed Kafka topic → signals Temporal workflow
public record DeliveryFailedEvent(
        String orderId,
        String reason
) {}
