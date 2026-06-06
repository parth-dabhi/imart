package com.imart.inventoryservice.service;

import com.imart.inventoryservice.dto.*;
import com.imart.inventoryservice.projection.StockAvailability;

import java.util.List;
import java.util.UUID;

public interface StockService {
    StockResponse createStock(StockRequest request);
    StockResponse getStock(String productId, UUID darkStoreId);
    StockAvailabilityResponse checkAvailability(String productId, UUID darkStoreId);
    BulkAvailabilityResponse checkBulkAvailability(List<String> productIds, UUID darkStoreId);

    // Inward: add quantity (restocking)
    void addStock(String productId, UUID darkStoreId, StockAdjustRequest request);

    // Decrease: manual decrement (e.g., damaged goods). Fails if insufficient available stock.
    void decreaseStock(String productId, UUID darkStoreId, StockAdjustRequest request);

    // Reserve at checkout — fails with InsufficientStockException if not enough
    void reserveStock(String productId, UUID darkStoreId, int quantity);

    // Commit on payment success — deducts quantity + releases reservation
    void commitStock(String productId, UUID darkStoreId, int quantity);

    // Release reservation on payment failure / order cancel
    void releaseStock(String productId, UUID darkStoreId, int quantity);

    // Reserve all items atomically — rolls back every reservation if any item fails
    void reserveBulkStock(BulkReserveRequest request);

    // Release reservations for multiple items atomically — rolls back if any release fails
    void releaseBulkStock(BulkReleaseRequest request);

    // Commit stock for multiple items atomically on payment success — rolls back if any commit fails
    void commitBulkStock(BulkCommitRequest request);
}
