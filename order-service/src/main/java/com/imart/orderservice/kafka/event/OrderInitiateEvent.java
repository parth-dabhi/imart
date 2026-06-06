package com.imart.orderservice.kafka.event;

import java.math.BigDecimal;
import java.util.List;

// Consumed from Cart Service — triggers workflow start
public record OrderInitiateEvent(
        String userId,
        String darkStoreId,
        String addressId,
        BigDecimal totalAmount,
        List<OrderItem> items
) {
    public record OrderItem(
            String productId,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}
}
