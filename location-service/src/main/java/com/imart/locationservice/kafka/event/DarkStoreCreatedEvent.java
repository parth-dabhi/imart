package com.imart.locationservice.kafka.event;

// Published by Inventory Service when a dark store is created or reactivated
public record DarkStoreCreatedEvent(
        String id,
        String name,
        double latitude,
        double longitude
) {}
