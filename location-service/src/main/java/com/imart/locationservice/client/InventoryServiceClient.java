package com.imart.locationservice.client;

import com.imart.locationservice.dto.DarkStoreResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "inventory-service")
public interface InventoryServiceClient {

    // Called once on startup to seed Redis GEO index
    @GetMapping("/api/v1/dark-stores")
    List<DarkStoreResponse> getAllActiveDarkStores(@RequestParam("isActive") boolean isActive);
}
