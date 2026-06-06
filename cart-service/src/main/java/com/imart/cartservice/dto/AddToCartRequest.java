package com.imart.cartservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AddToCartRequest(

        @NotBlank(message = "productId is required")
        String productId,

        @NotBlank(message = "darkStoreId is required")
        String darkStoreId,

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        Integer quantity
) {}
