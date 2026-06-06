package com.imart.deliveryservice.kafka.event;

// Published to Kafka → Order Service consumes → signals Temporal workflow
public record DeliveryAcceptedEvent(
        String orderId,
        String riderId,
        String riderName,
        String riderPhone
) {}
