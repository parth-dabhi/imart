package com.imart.inventoryservice.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

public record ProductRequest (

    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    String name,

    String description,

    @Size(max = 255, message = "Category must not exceed 255 characters")
    String category,

    @Size(max = 1024, message = "Image URL must not exceed 1024 characters")
    String imageUrl,

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Price must have up to 8 integer digits and 2 decimal places")
    BigDecimal price,

    @Pattern(regexp = "^(kg|litre|piece)$", message = "Unit must be one of: kg, litre, piece")
    String unit
) {}
