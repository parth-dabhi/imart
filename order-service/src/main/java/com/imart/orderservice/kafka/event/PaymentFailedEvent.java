package com.imart.orderservice.kafka.event;

public record PaymentFailedEvent(
        String orderId,
        String reason
) {}
