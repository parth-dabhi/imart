package com.imart.cartservice.client;

import com.imart.cartservice.dto.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "inventory-service")   // matches spring.application.name in inventory-service
public interface InventoryServiceClient {

    @GetMapping("/api/v1/stocks/availability")
    StockAvailabilityResponse checkAvailability(
            @RequestParam String productId,
            @RequestParam String darkStoreId
    );

    @PostMapping("/api/v1/stocks/availability/bulk")
    BulkAvailabilityResponse checkBulkAvailability(
            @RequestBody BulkAvailabilityRequest request
    );

    @GetMapping("/api/v1/products/{id}")
    ProductResponse getProductById(
            @PathVariable String id
    );

    @GetMapping("/api/v1/products/bulk")
    BulkProductResponse getProductsByIds(
            @RequestParam List<String> ids
    );
}
