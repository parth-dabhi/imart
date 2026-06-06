package com.imart.deliveryservice.controller;

import com.imart.deliveryservice.dto.LocationUpdateRequest;
import com.imart.deliveryservice.dto.RiderRequest;
import com.imart.deliveryservice.dto.RiderResponse;
import com.imart.deliveryservice.service.RiderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/riders")
@RequiredArgsConstructor
public class RiderController {

    private final RiderService riderService;

    /**
     * POST /api/v1/riders
     * Register a new rider.
     */
    @PostMapping
    public ResponseEntity<RiderResponse> registerRider(
            @Valid @RequestBody RiderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(riderService.registerRider(request));
    }

    /**
     * GET /api/v1/riders/{riderId}
     * Get rider profile.
     */
    @GetMapping("/{riderId}")
    public ResponseEntity<RiderResponse> getRider(@PathVariable UUID riderId) {
        return ResponseEntity.ok(riderService.getRider(riderId));
    }

    /**
     * POST /api/v1/riders/{riderId}/online?darkStoreId=
     * Rider arrives at dark store and goes online.
     * Adds to FIFO pool — ready for order assignment.
     */
    @PostMapping("/{riderId}/online")
    public ResponseEntity<RiderResponse> goOnline(
            @PathVariable UUID riderId,
            @RequestParam UUID darkStoreId) {
        return ResponseEntity.ok(riderService.goOnline(riderId, darkStoreId));
    }

    /**
     * POST /api/v1/riders/{riderId}/offline
     * Rider goes offline — removed from FIFO pool.
     * Only allowed when AVAILABLE (not mid-delivery).
     */
    @PostMapping("/{riderId}/offline")
    public ResponseEntity<RiderResponse> goOffline(@PathVariable UUID riderId) {
        return ResponseEntity.ok(riderService.goOffline(riderId));
    }

    /**
     * PATCH /api/v1/riders/{riderId}/location
     * Rider app sends live location every ~10s while in transit.
     * Updates Redis GEO + broadcasts to customer via WebSocket.
     */
    @PatchMapping("/{riderId}/location")
    public ResponseEntity<Void> updateLocation(
            @PathVariable UUID riderId,
            @RequestParam UUID orderId,
            @Valid @RequestBody LocationUpdateRequest request) {
        riderService.updateLocation(riderId, orderId, request);
        return ResponseEntity.ok().build();
    }
}
