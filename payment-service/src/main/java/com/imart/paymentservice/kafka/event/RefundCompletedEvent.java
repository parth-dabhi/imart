package com.imart.paymentservice.kafka.event;

public record RefundCompletedEvent(
        String orderId,
        String paymentId
) {}
