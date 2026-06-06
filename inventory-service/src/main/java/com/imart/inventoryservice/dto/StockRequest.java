package com.imart.inventoryservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StockRequest(

        @NotBlank(message = "productId is required")
        String productId,           // MongoDB product document ID (UUID string)

        @NotNull(message = "darkStoreId is required")
        UUID darkStoreId,

        @NotNull(message = "quantity is required")
        @Min(value = 0, message = "quantity must be 0 or greater")
        Integer quantity
) {}
