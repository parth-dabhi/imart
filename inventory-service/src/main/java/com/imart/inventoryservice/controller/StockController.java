package com.imart.inventoryservice.controller;

import com.imart.inventoryservice.dto.*;
import com.imart.inventoryservice.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/stocks")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;

    /**
     * POST /api/v1/stocks
     * Create initial stock entry for a product in a dark store.
     */
    @PostMapping
    public ResponseEntity<StockResponse> createStock(
            @Valid @RequestBody StockRequest request

    ) {
        log.info("createStock - product={}, darkStore={}", request.productId(), request.darkStoreId());
        try {
            StockResponse response = stockService.createStock(request);
            log.info("createStock - created id={}", response.id());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("createStock - error for product={}", request.productId(), e);
            throw e;
        }
    }

    /**
     * GET /api/v1/stocks?productId=&darkStoreId=
     * Full stock details for a product in a specific dark store.
     */
    @GetMapping
    public ResponseEntity<StockResponse> getStock(
            @RequestParam String productId,
            @RequestParam UUID darkStoreId
    ) {
        log.debug("getStock - product={}, darkStore={}", productId, darkStoreId);
        try {
            StockResponse response = stockService.getStock(productId, darkStoreId);
            log.debug("getStock - available={}, reserved={}", response.available(), response.reserved());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("getStock - error product={}, store={}", productId, darkStoreId, e);
            throw e;
        }
    }

    /**
     * GET /api/v1/stocks/availability?productId=&darkStoreId=
     * Lightweight availability check — used by Cart Service.
     * Returns only quantity, reserved, available via projection.
     */
    @GetMapping("/availability")
    public ResponseEntity<StockAvailabilityResponse> checkAvailability(
            @RequestParam String productId,
            @RequestParam UUID darkStoreId
    ) {
        log.debug("checkAvailability - product={}, darkStore={}", productId, darkStoreId);
        try {
            StockAvailabilityResponse response = stockService.checkAvailability(productId, darkStoreId);
            log.debug("checkAvailability - qty={}, reserved={}, available={}", response.quantity(), response.reserved(), response.available());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.warn("checkAvailability failed product={}, store={} - {}", productId, darkStoreId, e.getMessage());
            throw e;
        }
    }

    /**
     * POST /api/v1/stocks/availability/bulk
     * Batch availability check for multiple products — used by Cart Service.
     * Lightweight check that returns only quantity, reserved, available for each product.
     * Gracefully skips products not found and returns what's available.
     */
    @PostMapping("/availability/bulk")
    public ResponseEntity<BulkAvailabilityResponse> checkBulkAvailability(
            @Valid @RequestBody BulkAvailabilityRequest request
    ) {
        log.info("checkBulkAvailability - productCount={}, darkStore={}", request.productIds().size(), request.darkStoreId());
        try {
            BulkAvailabilityResponse response = stockService.checkBulkAvailability(request.productIds(), request.darkStoreId());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("checkBulkAvailability - error", e);
            throw e;
        }
    }

    @PatchMapping("/add")
    public ResponseEntity<Void> addStock(
            @RequestParam String productId,
            @RequestParam UUID darkStoreId,
            @Valid @RequestBody StockAdjustRequest request
    ) {
        log.info("addStock - product={}, darkStore={}, qty={}", productId, darkStoreId, request.quantity());
        try {
            stockService.addStock(productId, darkStoreId, request);
            log.info("addStock - done product={}", productId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("addStock - error product={}", productId, e);
            throw e;
        }
    }

    /**
     * PATCH /api/v1/stocks/reserve
     * Reserve stock at checkout — called by Order Service.
     * Fails with 409 CONFLICT if insufficient available stock .
     */
    @PatchMapping("/reserve")
    public ResponseEntity<Void> reserveStock(
            @RequestParam String productId,
            @RequestParam UUID darkStoreId,
            @RequestParam int quantity
    ) {
        log.info("reserveStock - product={}, darkStore={}, qty={}", productId, darkStoreId, quantity);
        try {
            stockService.reserveStock(productId, darkStoreId, quantity);
            log.info("reserveStock - done product={}", productId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.warn("reserveStock failed product={} - {}", productId, e.getMessage());
            throw e;
        }
    }

    /**
     * POST /api/v1/stocks/reserve/bulk
     * Reserve stock for multiple products atomically — called by Order Service at checkout.
     * If ANY item fails (insufficient stock, invalid qty, product not found),
     * ALL reservations made in this request are rolled back automatically.
     * Returns 204 No Content on full success.
     * Returns 409 Conflict with failing productId on any failure (all rolled back).
     */
    @PostMapping("/reserve/bulk")
    public ResponseEntity<Void> reserveBulkStock(
            @Valid @RequestBody BulkReserveRequest request
    ) {
        log.info("reserveBulkStock - darkStore={}, itemCount={}", request.darkStoreId(), request.items().size());
        try {
            stockService.reserveBulkStock(request);
            log.info("reserveBulkStock - all items reserved successfully, darkStore={}", request.darkStoreId());
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.warn("reserveBulkStock failed - darkStore={}, reason={}", request.darkStoreId(), e.getMessage());
            throw e;
        }
    }

    /**
     * PATCH /api/v1/stocks/commit?productId=&darkStoreId=&quantity=
     * Commit stock on payment success — deducts quantity + releases reservation.
     * Called by Order Service saga.
     */
    @PatchMapping("/commit")
    public ResponseEntity<Void> commitStock(
            @RequestParam String productId,
            @RequestParam UUID darkStoreId,
            @RequestParam int quantity
    ) {
        log.info("commitStock - product={}, darkStore={}, qty={}", productId, darkStoreId, quantity);
        try {
            stockService.commitStock(productId, darkStoreId, quantity);
            log.info("commitStock - done product={}", productId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("commitStock - error product={}", productId, e);
            throw e;
        }
    }

    /**
     * POST /api/v1/stocks/commit/bulk
     * Commit stock for multiple products atomically on payment success —
     * deducts quantity + releases reservation for each item.
     * If ANY item fails (insufficient reserved stock), ALL commits in this request are rolled back.
     *
     * Request body:
     * {
     *   "darkStoreId": "uuid",
     *   "items": [
     *     { "productId": "abc", "quantity": 2 },
     *     { "productId": "xyz", "quantity": 1 }
     *   ]
     * }
     *
     * Returns 204 No Content on full success.
     * Returns 409 Conflict on any failure (all rolled back).
     */
    @PostMapping("/commit/bulk")
    public ResponseEntity<Void> commitBulkStock(
            @Valid @RequestBody BulkCommitRequest request
    ) {
        log.info("commitBulkStock - darkStore={}, itemCount={}", request.darkStoreId(), request.items().size());
        try {
            stockService.commitBulkStock(request);
            log.info("commitBulkStock - all items committed successfully, darkStore={}", request.darkStoreId());
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.error("commitBulkStock failed - darkStore={}, reason={}", request.darkStoreId(), e.getMessage());
            throw e;
        }
    }

    /**
     * PATCH /api/v1/stocks/release?productId=&darkStoreId=&quantity=
     * Release reservation on payment failure or order cancel.
     * Called by Order Service saga compensating transaction.
     */
    @PatchMapping("/release")
    public ResponseEntity<Void> releaseStock(
            @RequestParam String productId,
            @RequestParam UUID darkStoreId,
            @RequestParam int quantity
    ) {
        log.info("releaseStock - product={}, darkStore={}, qty={}", productId, darkStoreId, quantity);
        try {
            stockService.releaseStock(productId, darkStoreId, quantity);
            log.info("releaseStock - done product={}", productId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("releaseStock - error product={}", productId, e);
            throw e;
        }
    }

    /**
     * POST /api/v1/stocks/release/bulk
     * Release reservations for multiple products atomically — called by Order Service
     * on payment failure or order cancellation.
     * If ANY item fails (no reservation found), ALL releases in this request are rolled back.
     * Returns 204 No Content on full success.
     * Returns 409 Conflict on any failure (all rolled back).
     */
    @PostMapping("/release/bulk")
    public ResponseEntity<Void> releaseBulkStock(
            @Valid @RequestBody BulkReleaseRequest request
    ) {
        log.info("releaseBulkStock - darkStore={}, itemCount={}", request.darkStoreId(), request.items().size());
        try {
            stockService.releaseBulkStock(request);
            log.info("releaseBulkStock - all items released successfully, darkStore={}", request.darkStoreId());
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.warn("releaseBulkStock failed - darkStore={}, reason={}", request.darkStoreId(), e.getMessage());
            throw e;
        }
    }

    /**
     * PATCH /api/v1/stocks/decrease?productId=&darkStoreId=
     * Manual decrease of physical stock (e.g., damaged goods).
     * Body: { "quantity": <int> }
     * Fails with 409 CONFLICT if insufficient available stock.
     */
    @PatchMapping("/decrease")
    public ResponseEntity<Void> decreaseStock(
            @RequestParam String productId,
            @RequestParam UUID darkStoreId,
            @Valid @RequestBody StockAdjustRequest request
    ) {
        log.info("decreaseStock - product={}, darkStore={}, qty={}", productId, darkStoreId, request.quantity());
        try {
            stockService.decreaseStock(productId, darkStoreId, request);
            log.info("decreaseStock - done product={}", productId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("decreaseStock - error product={}", productId, e);
            throw e;
        }
    }
}
