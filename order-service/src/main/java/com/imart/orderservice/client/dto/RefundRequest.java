package com.imart.orderservice.client.dto;

import java.util.UUID;

public record RefundRequest(
        UUID orderId
) {}
