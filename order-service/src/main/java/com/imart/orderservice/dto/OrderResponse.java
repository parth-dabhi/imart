package com.imart.orderservice.dto;

import com.imart.orderservice.enums.FailureReason;
import com.imart.orderservice.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID userId,
        UUID darkStoreId,
        OrderStatus status,
        BigDecimal totalAmount,
        UUID addressId,
        Object addressSnapshot,
        FailureReason failureReason,
        String workflowId,
        List<OrderItemResponse> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
