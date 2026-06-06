package com.imart.orderservice.client;

import com.imart.orderservice.client.dto.BulkCommitRequest;
import com.imart.orderservice.client.dto.BulkReleaseRequest;
import com.imart.orderservice.client.dto.BulkReserveRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "inventory-service")
public interface InventoryServiceClient {

    // Reserve stock for all order items in one atomic call
    @PostMapping("/api/v1/stocks/reserve/bulk")
    void reserveBulkStock(@RequestBody BulkReserveRequest request);

    // Release reservations for all items in one atomic call (payment failure / cancel)
    @PostMapping("/api/v1/stocks/release/bulk")
    void releaseBulkStock(@RequestBody BulkReleaseRequest request);

    // Commit stock for all items in one atomic call (delivery complete)
    @PostMapping("/api/v1/stocks/commit/bulk")
    void commitBulkStock(@RequestBody BulkCommitRequest request);
}
