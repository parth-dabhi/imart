package com.imart.paymentservice.kafka.event;

public record PaymentFailedEvent(
        String orderId,
        String reason
) {}
