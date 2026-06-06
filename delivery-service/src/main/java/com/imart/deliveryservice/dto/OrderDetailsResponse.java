package com.imart.deliveryservice.dto;

import java.math.BigDecimal;
import java.util.List;

// Mapped from Order Service Feign response — only fields Delivery needs
public record OrderDetailsResponse(
        String id,
        String userId,
        String darkStoreId,
        BigDecimal totalAmount,
        Object addressSnapshot,         // JSONB map from Order Service
        List<OrderItem> items
) {
    public record OrderItem(
            String productId,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}
}
