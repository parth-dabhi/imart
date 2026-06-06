package com.imart.cartservice.dto;

import java.util.List;
import java.util.UUID;

public record BulkAvailabilityRequest(
        UUID darkStoreId,
        List<String> productIds
) {}

