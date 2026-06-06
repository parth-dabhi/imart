package com.imart.deliveryservice.enums;

public enum DeliveryStatus {
    PENDING_ACCEPTANCE,     // waiting for rider to accept (60s window)
    ASSIGNED,               // rider accepted
    PICKED_UP,              // bag collected from dark store
    IN_TRANSIT,             // rider riding to customer
    REACHED,                // rider at customer doorstep
    DELIVERED,              // order handed to customer
    FAILED                  // all riders timed out / no riders available
}
