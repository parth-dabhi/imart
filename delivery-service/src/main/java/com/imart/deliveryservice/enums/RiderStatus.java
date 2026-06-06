package com.imart.deliveryservice.enums;

public enum RiderStatus {
    AVAILABLE,      // at dark store, ready for orders
    ASSIGNED,       // order assigned, heading to dark store to pick up
    PICKED_UP,      // bag collected, heading to customer
    IN_TRANSIT,     // riding to customer
    REACHED,        // at customer location
    OFFLINE         // not available
}
