package com.imart.locationservice.dto;

// Internal model: dark store meta decoded from Redis
public record DarkStoreMeta(
        String darkStoreId,
        String name,
        double latitude,        // decoded from geohash
        double longitude,       // decoded from geohash
        String geohash,
        double airDistanceMeters  // populated after GEOSEARCH
) {}
