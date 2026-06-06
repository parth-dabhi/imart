package com.imart.cartservice.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        String productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        boolean isOutOfStock
) {}
