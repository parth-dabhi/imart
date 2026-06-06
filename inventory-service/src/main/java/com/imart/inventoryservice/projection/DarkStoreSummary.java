package com.imart.inventoryservice.projection;

import java.math.BigDecimal;
import java.util.UUID;

public interface DarkStoreSummary {
    UUID getId();
    String getName();
    String getPincode();
    String getGeohash();
    Boolean getIsActive();
    double getLatitude();
    double getLongitude();
}
