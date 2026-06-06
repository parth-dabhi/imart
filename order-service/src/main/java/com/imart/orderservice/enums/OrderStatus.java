package com.imart.orderservice.enums;

public enum OrderStatus {
    PENDING,        // order created, saga starting
    CONFIRMED,      // stock reserved
    PAID,           // payment success
    DISPATCHED,     // rider assigned and picked up
    DELIVERED,      // order delivered
    CANCELLED,      // failed at stock or payment — compensated
    FAILED          // failed at delivery — compensated
}
