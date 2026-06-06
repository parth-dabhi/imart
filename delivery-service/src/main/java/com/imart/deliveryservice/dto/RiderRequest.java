package com.imart.deliveryservice.dto;

import com.imart.deliveryservice.enums.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RiderRequest(
        @NotBlank(message = "name is required")
        String name,

        @NotBlank(message = "phone is required")
        String phone,

        @NotNull(message = "vehicleType is required")
        VehicleType vehicleType,

        @NotNull(message = "darkStoreId is required")
        String darkStoreId
) {}
