package com.imart.cartservice.dto;

import jakarta.validation.constraints.NotBlank;

public record CheckoutRequest(

        @NotBlank(message = "addressId is required")
        String addressId,

        @NotBlank(message = "darkStoreId is required")
        String darkStoreId
) {}