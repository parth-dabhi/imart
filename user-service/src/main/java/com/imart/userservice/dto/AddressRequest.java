package com.imart.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest (
    @NotBlank(message = "Label is required")
    @Size(max = 20, message = "Label must not exceed 20 characters")
    String label,

    @NotBlank(message = "Address line is required")
    @Size(max = 500, message = "Address line must not exceed 500 characters")
    String addressLine,

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must not exceed 100 characters")
    String city,

    @NotBlank(message = "Pincode is required")
    @Size(max = 6, message = "Pincode must not exceed 6 characters")
    @Pattern(regexp = "^[A-Za-z0-9\\-\\s]{3,10}$", message = "Pincode is invalid")
    String pincode,

    @Digits(integer = 2, fraction = 6, message = "Latitude must have up to 2 integer digits and 6 decimal places")
    @DecimalMin(value = "-90.000000", message = "Latitude must be greater than or equal to -90.0")
    @DecimalMax(value = "90.000000", message = "Latitude must be less than or equal to 90.0")
    double latitude,

    @Digits(integer = 3, fraction = 6, message = "Longitude must have up to 3 integer digits and 6 decimal places")
    @DecimalMin(value = "-180.000000", message = "Longitude must be greater than or equal to -180.0")
    @DecimalMax(value = "180.000000", message = "Longitude must be less than or equal to 180.0")
    double longitude,

    Boolean isDefault
) { }
