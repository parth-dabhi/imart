package com.imart.inventoryservice.service;

import com.imart.inventoryservice.dto.DarkStoreRequest;
import com.imart.inventoryservice.dto.DarkStoreResponse;
import com.imart.inventoryservice.entity.DarkStore;
import com.imart.inventoryservice.exception.ResourceNotFoundException;
import com.imart.inventoryservice.projection.DarkStoreSummary;
import com.imart.inventoryservice.repository.DarkStoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DarkStoreServiceImpl implements DarkStoreService {

    private final DarkStoreRepository darkStoreRepository;

    @Override
    @Transactional
    public DarkStoreResponse createDarkStore(
            DarkStoreRequest request
    ) {
        log.info("Creating new dark store - Name: {}, Location: ({}, {}), Pincode: {}", 
                request.name(), request.latitude(), request.longitude(), request.pincode());
        
        try {
            DarkStore darkStore = DarkStore.builder()
                    .name(request.name())
                    .latitude(request.latitude())
                    .longitude(request.longitude())
                    .geohash(request.geohash())
                    .pincode(request.pincode())
                    .isActive(request.isActive() != null ? request.isActive() : true)
                    .build();

            DarkStore savedDarkStore = darkStoreRepository.save(darkStore);
            log.info("Dark store created successfully - DarkStoreId: {}, Name: {}, Active: {}", 
                    savedDarkStore.getId(), savedDarkStore.getName(), savedDarkStore.getIsActive());
            return mapToResponse(savedDarkStore);
        } catch (Exception e) {
            log.error("Error creating dark store - Name: {} - Error: {}", request.name(), e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<DarkStoreResponse> getAllDarkStores(
            Boolean isActive
    ) {
        if (isActive != null) {
            log.debug("Fetching dark stores with active status: {}", isActive);
            List<DarkStoreSummary> stores = darkStoreRepository.findByIsActive(isActive);
            log.debug("Retrieved {} dark stores with active={}", stores.size(), isActive);
            return stores.stream()
                    .map(store -> new DarkStoreResponse(
                            store.getId(),
                            store.getName(),
                            store.getLatitude(),
                            store.getLongitude(),
                            store.getGeohash(),
                            store.getPincode(),
                            store.getIsActive()
                    ))
                    .toList();
        }
        
        log.debug("Fetching all dark stores without status filter");
        List<DarkStoreSummary> allStores = darkStoreRepository.findAllProjectedBy();
        log.debug("Retrieved {} dark stores total", allStores.size());
        return allStores.stream()
                .map(store -> new DarkStoreResponse(
                        store.getId(),
                        store.getName(),
                        store.getLatitude(),
                        store.getLongitude(),
                        store.getGeohash(),
                        store.getPincode(),
                        store.getIsActive()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DarkStoreResponse getDarkStoreById(
            UUID id
    ) {
        log.debug("Fetching dark store by ID: {}", id);
        try {
            DarkStore darkStore = darkStoreRepository.findById(id)
                    .orElseThrow(() -> {
                        log.warn("Dark store not found - DarkStoreId: {}", id);
                        return new ResourceNotFoundException("Dark store not found with id: " + id);
                    });
            log.debug("Dark store retrieved successfully - DarkStoreId: {}, Name: {}", id, darkStore.getName());
            return mapToResponse(darkStore);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error fetching dark store - DarkStoreId: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public DarkStoreResponse updateDarkStore(
            UUID id,
            DarkStoreRequest request
    ) {
        log.info("Updating dark store - DarkStoreId: {}, NewName: {}, NewPincode: {}", 
                id, request.name(), request.pincode());
        
        try {
            DarkStore darkStore = darkStoreRepository.findById(id)
                    .orElseThrow(() -> {
                        log.error("Dark store not found for update - DarkStoreId: {}", id);
                        return new ResourceNotFoundException("Dark store not found with id: " + id);
                    });

            darkStore.setName(request.name());
            darkStore.setLatitude(request.latitude());
            darkStore.setLongitude(request.longitude());
            darkStore.setGeohash(request.geohash());
            darkStore.setPincode(request.pincode());
            if (request.isActive() != null) {
                darkStore.setIsActive(request.isActive());
            }

            DarkStore updatedDarkStore = darkStoreRepository.save(darkStore);
            log.info("Dark store updated successfully - DarkStoreId: {}, Name: {}, Active: {}", 
                    updatedDarkStore.getId(), updatedDarkStore.getName(), updatedDarkStore.getIsActive());
            return mapToResponse(updatedDarkStore);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating dark store - DarkStoreId: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public DarkStoreResponse toggleActive(
            UUID id
    ) {
        log.info("Toggling active status for dark store - DarkStoreId: {}", id);
        
        try {
            DarkStore darkStore = darkStoreRepository.findById(id)
                    .orElseThrow(() -> {
                        log.error("Dark store not found for toggle - DarkStoreId: {}", id);
                        return new ResourceNotFoundException("Dark store not found with id: " + id);
                    });
            
            boolean previousStatus = darkStore.getIsActive();
            darkStore.setIsActive(!previousStatus);
            DarkStore updatedDarkStore = darkStoreRepository.save(darkStore);
            
            log.info("Dark store active status toggled successfully - DarkStoreId: {}, PreviousStatus: {}, NewStatus: {}", 
                    updatedDarkStore.getId(), previousStatus, updatedDarkStore.getIsActive());
            return mapToResponse(updatedDarkStore);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error toggling dark store status - DarkStoreId: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    private DarkStoreResponse mapToResponse(
            DarkStore darkStore
    ) {
        return new DarkStoreResponse(
                darkStore.getId(),
                darkStore.getName(),
                darkStore.getLatitude(),
                darkStore.getLongitude(),
                darkStore.getGeohash(),
                darkStore.getPincode(),
                darkStore.getIsActive()
        );
    }
}
