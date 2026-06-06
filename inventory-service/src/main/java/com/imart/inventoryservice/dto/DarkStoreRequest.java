package com.imart.inventoryservice.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

public record DarkStoreRequest (

    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    String name,

    @NotNull(message = "Latitude is required")
    @Digits(integer = 3, fraction = 7, message = "Latitude must have up to 3 integer digits and 7 decimal places")
    @DecimalMin(value = "-90.0000000", message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0000000", message = "Latitude must be <= 90")
    double latitude,

    @NotNull(message = "Longitude is required")
    @Digits(integer = 4, fraction = 7, message = "Longitude must have up to 4 integer digits and 7 decimal places")
    @DecimalMin(value = "-180.0000000", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0000000", message = "Longitude must be <= 180")
    double longitude,

    @Size(max = 12, message = "Geohash must not exceed 12 characters")
    String geohash,

    @Size(max = 20, message = "Pincode must not exceed 20 characters")
    String pincode,

    Boolean isActive
) {}
