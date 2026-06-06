package com.imart.paymentservice.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record ProcessPaymentRequest(
        @NotNull UUID orderId,
        @NotNull UUID userId,
        @NotNull BigDecimal amount,
        @NotNull String idempotencyKey
) {}
