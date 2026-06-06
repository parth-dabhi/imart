package com.imart.cartservice.kafka.event;

import java.math.BigDecimal;
import java.util.List;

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
