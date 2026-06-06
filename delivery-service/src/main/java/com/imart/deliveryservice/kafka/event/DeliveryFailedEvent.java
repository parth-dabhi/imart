package com.imart.deliveryservice.kafka.event;

// Published when all riders timed out → Order Service compensates
public record DeliveryFailedEvent(
        String orderId,
        String reason
) {}
