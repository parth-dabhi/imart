package com.imart.orderservice.temporal.activity;

import com.imart.orderservice.client.InventoryServiceClient;
import com.imart.orderservice.client.dto.BulkCommitRequest;
import com.imart.orderservice.client.dto.BulkReleaseRequest;
import com.imart.orderservice.client.dto.BulkReserveRequest;
import com.imart.orderservice.kafka.event.OrderInitiateEvent;
import io.temporal.spring.boot.ActivityImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@ActivityImpl(taskQueues = "order-task-queue")
@RequiredArgsConstructor
@Slf4j
public class InventoryActivityImpl implements InventoryActivity {

    private final InventoryServiceClient inventoryServiceClient;

    @Override
    public void reserveStock(List<OrderInitiateEvent.OrderItem> items, String darkStoreId) {
        log.info("Reserving stock for {} items in darkStore: {}", items.size(), darkStoreId);

        BulkReserveRequest request = new BulkReserveRequest(
                UUID.fromString(darkStoreId),
                items.stream()
                        .map(item -> new BulkReserveRequest.Item(item.productId(), item.quantity()))
                        .toList()
        );

        // Single bulk call — atomic: any failure rolls back all reservations
        inventoryServiceClient.reserveBulkStock(request);
        log.info("Bulk reserve done for darkStore={}, itemCount={}", darkStoreId, items.size());
    }

    @Override
    public void releaseStock(List<OrderInitiateEvent.OrderItem> items, String darkStoreId) {
        log.info("Releasing stock for {} items in darkStore: {}", items.size(), darkStoreId);

        BulkReleaseRequest request = new BulkReleaseRequest(
                UUID.fromString(darkStoreId),
                items.stream()
                        .map(item -> new BulkReleaseRequest.Item(item.productId(), item.quantity()))
                        .toList()
        );

        // Single bulk call — atomic: any failure rolls back all releases
        inventoryServiceClient.releaseBulkStock(request);
        log.info("Bulk release done for darkStore={}, itemCount={}", darkStoreId, items.size());
    }

    @Override
    public void commitStock(List<OrderInitiateEvent.OrderItem> items, String darkStoreId) {
        log.info("Committing stock for {} items in darkStore: {}", items.size(), darkStoreId);

        BulkCommitRequest request = new BulkCommitRequest(
                UUID.fromString(darkStoreId),
                items.stream()
                        .map(item -> new BulkCommitRequest.Item(item.productId(), item.quantity()))
                        .toList()
        );

        // Single bulk call — atomic: any failure rolls back all commits
        inventoryServiceClient.commitBulkStock(request);
        log.info("Bulk commit done for darkStore={}, itemCount={}", darkStoreId, items.size());
    }
}
