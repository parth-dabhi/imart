package com.imart.inventoryservice.projection;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Lightweight projection for stock availability check.
 * Used by Cart Service validation — returns only fields needed,
 * avoids loading full entity.
 */
public interface StockAvailability {
    UUID getId();
    int getQuantity();
    int getReserved();

    default int getAvailable() {
        return getQuantity() - getReserved();
    }
}
