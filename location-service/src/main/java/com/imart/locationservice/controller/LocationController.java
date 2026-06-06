package com.imart.locationservice.controller;

import com.imart.locationservice.dto.NearestStoreRequest;
import com.imart.locationservice.dto.NearestStoreResponse;
import com.imart.locationservice.service.GeoIndexService;
import com.imart.locationservice.service.LocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/location")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;
    private final GeoIndexService geoIndexService;

    /**
     * POST /api/v1/location/nearest-store
     * Main endpoint — called by Cart Service on app open.
     * Returns nearest serviceable dark store by actual road distance.
     */
    @PostMapping("/nearest-store")
    public ResponseEntity<NearestStoreResponse> findNearestStore(
            @Valid @RequestBody NearestStoreRequest request
    ) {
        return ResponseEntity.ok(locationService.findNearestStore(request));
    }

    /**
     * GET /api/v1/location/dark-stores/count
     * Health check — how many dark stores are currently indexed in Redis.
     */
    @GetMapping("/dark-stores/count")
    public ResponseEntity<Long> getDarkStoreCount() {
        return ResponseEntity.ok(geoIndexService.getDarkStoreCount());
    }
}
