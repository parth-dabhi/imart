package com.imart.inventoryservice.service;

import com.imart.inventoryservice.dto.DarkStoreRequest;
import com.imart.inventoryservice.dto.DarkStoreResponse;
import com.imart.inventoryservice.projection.DarkStoreSummary;

import java.util.List;
import java.util.UUID;

public interface DarkStoreService {
    DarkStoreResponse createDarkStore(DarkStoreRequest request);
    List<DarkStoreResponse> getAllDarkStores(Boolean isActive);
    DarkStoreResponse getDarkStoreById(UUID id);
    DarkStoreResponse updateDarkStore(UUID id, DarkStoreRequest request);
    DarkStoreResponse toggleActive(UUID id);
}
