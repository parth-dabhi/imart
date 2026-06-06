package com.imart.inventoryservice.dto;

import java.util.List;

public record BulkAvailabilityResponse(
        List<StockAvailabilityResponse> availabilities
) { }
