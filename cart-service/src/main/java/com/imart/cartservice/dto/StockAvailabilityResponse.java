package com.imart.cartservice.dto;

import java.util.UUID;

public record StockAvailabilityResponse(
        UUID productId,
        int quantity,
        int reserved,
        int available
) {}