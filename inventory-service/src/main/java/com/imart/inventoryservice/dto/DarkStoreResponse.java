package com.imart.inventoryservice.dto;

import java.math.BigDecimal;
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
