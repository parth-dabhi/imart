package com.imart.deliveryservice.service;

import com.imart.deliveryservice.dto.LocationUpdateRequest;
import com.imart.deliveryservice.dto.RiderRequest;
import com.imart.deliveryservice.dto.RiderResponse;

import java.util.UUID;

public interface RiderService {

    RiderResponse registerRider(RiderRequest request);

    RiderResponse getRider(UUID riderId);

    RiderResponse goOnline(UUID riderId, UUID darkStoreId);

    RiderResponse goOffline(UUID riderId);

    void updateLocation(UUID riderId, UUID orderId, LocationUpdateRequest request);
}
