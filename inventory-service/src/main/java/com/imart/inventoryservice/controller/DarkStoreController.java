package com.imart.inventoryservice.controller;

import com.imart.inventoryservice.dto.DarkStoreRequest;
import com.imart.inventoryservice.dto.DarkStoreResponse;
import com.imart.inventoryservice.projection.DarkStoreSummary;
import com.imart.inventoryservice.service.DarkStoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/dark-stores")
@RequiredArgsConstructor
public class DarkStoreController {

    private final DarkStoreService darkStoreService;

    @PostMapping
    public ResponseEntity<DarkStoreResponse> createDarkStore(
            @Valid @RequestBody DarkStoreRequest request
    ) {
        log.info("Creating new dark store with name: {} at location ({}, {})", 
                request.name(), request.latitude(), request.longitude());
        try {
            DarkStoreResponse response = darkStoreService.createDarkStore(request);
            log.info("Dark store created successfully with ID: {} - Name: {}, Pincode: {}, Active: {}", 
                    response.id(), response.name(), response.pincode(), response.isActive());
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (Exception e) {
            log.error("Error creating dark store with name: {} - Error: {}", request.name(), e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping
    public ResponseEntity<List<DarkStoreResponse>> getAllDarkStores(
            @RequestParam(required = false) Boolean isActive
    ) {
        log.debug("Fetching all dark stores{}", isActive != null ? " with active status: " + isActive : "");
        try {
            List<DarkStoreResponse> stores = darkStoreService.getAllDarkStores(isActive);
            log.debug("Retrieved {} dark stores{}", stores.size(), isActive != null ? " with active=" + isActive : "");
            return ResponseEntity.ok(stores);
        } catch (Exception e) {
            log.error("Error fetching dark stores - Error: {}", e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<DarkStoreResponse> getDarkStoreById(
            @PathVariable UUID id
    ) {
        log.debug("Fetching dark store with ID: {}", id);
        try {
            DarkStoreResponse response = darkStoreService.getDarkStoreById(id);
            log.debug("Dark store retrieved successfully - ID: {}, Name: {}, Pincode: {}", 
                    response.id(), response.name(), response.pincode());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.warn("Dark store not found with ID: {} - Error: {}", id, e.getMessage());
            throw e;
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<DarkStoreResponse> updateDarkStore(
            @PathVariable UUID id,
            @Valid @RequestBody DarkStoreRequest request
    ) {
        log.info("Updating dark store with ID: {} - New name: {}, Pincode: {}", 
                id, request.name(), request.pincode());
        try {
            DarkStoreResponse response = darkStoreService.updateDarkStore(id, request);
            log.info("Dark store updated successfully - ID: {}, Name: {}, Active: {}", 
                    response.id(), response.name(), response.isActive());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error updating dark store with ID: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<DarkStoreResponse> toggleActive(
            @PathVariable UUID id
    ) {
        log.info("Toggling active status for dark store with ID: {}", id);
        try {
            DarkStoreResponse response = darkStoreService.toggleActive(id);
            log.info("Dark store active status toggled successfully - ID: {}, New status: {}", 
                    response.id(), response.isActive());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error toggling active status for dark store with ID: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }
}
