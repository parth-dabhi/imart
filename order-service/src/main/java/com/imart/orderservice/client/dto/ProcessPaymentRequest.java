package com.imart.orderservice.client.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProcessPaymentRequest(
        UUID orderId,
        UUID userId,
        BigDecimal amount,
        String idempotencyKey
) {}
