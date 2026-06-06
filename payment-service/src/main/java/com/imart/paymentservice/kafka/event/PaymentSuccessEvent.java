package com.imart.paymentservice.kafka.event;

import java.math.BigDecimal;

public record PaymentSuccessEvent(
        String orderId,
        String paymentId,
        BigDecimal amount
) {}
