package com.imart.inventoryservice.dto;

import java.util.UUID;

public record StockAvailabilityResponse(
        UUID productId,
        int quantity,
        int reserved,
        int available
) {}
