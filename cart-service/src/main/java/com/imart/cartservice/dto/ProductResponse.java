package com.imart.cartservice.dto;

import java.math.BigDecimal;

public record ProductResponse(
        String id,
        String description,
        String name,
        String category,
        String imageUrl,
        BigDecimal price,
        String unit
) {}
