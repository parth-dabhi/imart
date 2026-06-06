package com.imart.deliveryservice.dto;

import com.imart.deliveryservice.enums.DeliveryStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record DeliveryResponse(
        UUID id,
        UUID orderId,
        UUID riderId,
        String riderName,
        String riderPhone,
        UUID darkStoreId,
        DeliveryStatus status,
        int attempt,
        LocalDateTime assignedAt,
        LocalDateTime acceptedAt,
        LocalDateTime pickedUpAt,
        LocalDateTime reachedAt,
        LocalDateTime deliveredAt
) {}
