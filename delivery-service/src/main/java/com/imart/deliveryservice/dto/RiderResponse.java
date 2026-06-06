package com.imart.deliveryservice.dto;

import com.imart.deliveryservice.enums.RiderStatus;
import com.imart.deliveryservice.enums.VehicleType;

import java.util.UUID;

public record RiderResponse(
        UUID id,
        String name,
        String phone,
        UUID darkStoreId,
        RiderStatus status,
        VehicleType vehicleType
) {}
