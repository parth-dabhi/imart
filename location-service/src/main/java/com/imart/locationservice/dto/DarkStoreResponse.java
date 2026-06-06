package com.imart.locationservice.dto;

import java.util.UUID;

public record DarkStoreResponse (
        UUID id,
        String name,
        double latitude,
        double longitude,
        String geohash,
        String pincode,
        Boolean isActive
) { }
