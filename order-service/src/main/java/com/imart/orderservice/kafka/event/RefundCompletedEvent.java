package com.imart.orderservice.kafka.event;

public record RefundCompletedEvent(
        String orderId,
        String paymentId
) {}
