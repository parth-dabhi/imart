package com.imart.cartservice.dto;

import java.util.List;

public record BulkAvailabilityResponse(
        List<StockAvailabilityResponse> availabilities
) { }

