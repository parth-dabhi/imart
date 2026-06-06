package com.imart.orderservice.client;

import com.imart.orderservice.dto.AddressResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "user-service")
public interface UserServiceClient {

    // Fetch address to snapshot at order creation time
    @GetMapping("/api/v1/users/{userId}/addresses/{addressId}")
    AddressResponse getAddress(
            @PathVariable UUID userId,
            @PathVariable UUID addressId
    );
}
