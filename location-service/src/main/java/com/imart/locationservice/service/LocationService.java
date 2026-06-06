package com.imart.locationservice.service;

import com.imart.locationservice.dto.NearestStoreRequest;
import com.imart.locationservice.dto.NearestStoreResponse;

public interface LocationService {
    NearestStoreResponse findNearestStore(NearestStoreRequest request);
}
