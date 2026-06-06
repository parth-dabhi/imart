package com.imart.deliveryservice.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

// Returned to rider on order accept — full context needed to deliver
public record AcceptOrderResponse(
        String orderId,
        List<OrderDetailsResponse.OrderItem> items,
        BigDecimal totalAmount,
        CustomerDetails customer,
        StoreDetails darkStore
) {
    public record CustomerDetails(
            String name,
            String mobile,
            String addressLine,
            String city,
            String pincode,
            double latitude,
            double longitude,
            String googleMapsLink          // https://maps.google.com/?q={lat},{lng}
    ) {}

    public record StoreDetails(
            String darkStoreId,
            String googleMapsLink          // populated from dark store lat/lng if available
    ) {}
}
