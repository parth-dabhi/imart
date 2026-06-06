package com.imart.inventoryservice.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record StockResponse(
        UUID id,
        String productId,       // MongoDB document ID (UUID string)
        UUID darkStoreId,
        int quantity,
        int reserved,
        int available,          // computed: quantity - reserved
        LocalDateTime updatedAt
) {}
