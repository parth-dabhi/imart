package com.imart.locationservice.kafka.event;

// Published by Inventory Service when a dark store is deactivated
public record DarkStoreDeactivatedEvent(
        String id
) {}
