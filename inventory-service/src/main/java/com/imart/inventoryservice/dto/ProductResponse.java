package com.imart.inventoryservice.dto;

import java.math.BigDecimal;

public record ProductResponse (
    String id,
    String name,
    String description,
    String category,
    String imageUrl,
    BigDecimal price,
    String unit
) { }
