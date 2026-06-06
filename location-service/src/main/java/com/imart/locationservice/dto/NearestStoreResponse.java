package com.imart.locationservice.dto;

public record NearestStoreResponse(
        String darkStoreId,
        String name,
        double airDistanceMeters,       // from Redis GEOSEARCH
        double roadDistanceMeters,      // from Geoapify
        int estimatedMinutes            // from Geoapify (timeSeconds / 60)
) {}
