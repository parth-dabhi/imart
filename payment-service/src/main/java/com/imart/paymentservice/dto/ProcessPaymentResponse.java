package com.imart.paymentservice.dto;

import com.imart.paymentservice.enums.PaymentStatus;

public record ProcessPaymentResponse(
        String gatewayOrderId,
        PaymentStatus status
) {}
