package com.imart.orderservice.client.dto;

public record ProcessPaymentResponse(
        String gatewayOrderId,
        String status
) {}
