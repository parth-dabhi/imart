package com.imart.orderservice.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AddressResponse(
        UUID id,
        UUID userId,
        String label,
        String addressLine,
        String city,
        String pincode,
        double latitude,
        double longitude,
        Boolean isDefault,
        OffsetDateTime createdAt
) {}
