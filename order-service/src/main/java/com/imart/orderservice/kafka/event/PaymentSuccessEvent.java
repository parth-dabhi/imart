package com.imart.orderservice.kafka.event;

import java.math.BigDecimal;

public record PaymentSuccessEvent(
        String orderId,
        String paymentId,
        BigDecimal amount
) {}
