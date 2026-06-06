package com.imart.cartservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateCartItemRequest(

        @NotBlank(message = "darkStoreId is required")
        String darkStoreId,

        @NotNull(message = "quantity is required")
        @Min(value = 0, message = "quantity must be 0 or greater")
        Integer quantity                        // 0 means remove item
) {}
