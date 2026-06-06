package com.imart.inventoryservice.service;

import com.imart.inventoryservice.dto.*;
import com.imart.inventoryservice.entity.Stock;
import com.imart.inventoryservice.exception.InsufficientStockException;
import com.imart.inventoryservice.exception.ResourceNotFoundException;
import com.imart.inventoryservice.projection.StockAvailability;
import com.imart.inventoryservice.repository.DarkStoreRepository;
import com.imart.inventoryservice.repository.ProductRepository;
import com.imart.inventoryservice.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

    private final StockRepository stockRepository;
    private final ProductRepository productRepository;
    private final DarkStoreRepository darkStoreRepository;

    @Override
    @Transactional
    public StockResponse createStock(StockRequest request) {
        log.info("Creating stock entry - ProductId: {}, DarkStoreId: {}, InitialQuantity: {}", 
                request.productId(), request.darkStoreId(), request.quantity());
        
        // Validate product exists in MongoDB
        if (!productRepository.existsById(request.productId())) {
            log.error("Product validation failed - Product not found: {}", request.productId());
            throw new ResourceNotFoundException("Product not found: " + request.productId());
        }
        log.debug("Product validated successfully: {}", request.productId());
        
        // Validate dark store exists in PostgreSQL
        if (!darkStoreRepository.existsById(request.darkStoreId())) {
            log.error("DarkStore validation failed - DarkStore not found: {}", request.darkStoreId());
            throw new ResourceNotFoundException("Dark store not found: " + request.darkStoreId());
        }
        log.debug("Dark store validated successfully: {}", request.darkStoreId());
        
        // Prevent duplicate stock entry
        if (stockRepository.findByDarkStoreIdAndProductId(request.darkStoreId(), request.productId()).isPresent()) {
            log.error("Duplicate stock entry detected - ProductId: {}, DarkStoreId: {}", 
                    request.productId(), request.darkStoreId());
            throw new IllegalArgumentException("Stock entry already exists for this product and dark store");
        }

        Stock stock = Stock.builder()
                .productId(request.productId())
                .darkStoreId(request.darkStoreId())
                .quantity(request.quantity())
                .reserved(0)
                .build();

        Stock savedStock = stockRepository.save(stock);
        log.info("Stock entry created successfully - StockId: {}, Quantity: {}, Reserved: 0", 
                savedStock.getId(), savedStock.getQuantity());
        return toResponse(savedStock);
    }

    @Override
    @Transactional(readOnly = true)
    public StockResponse getStock(String productId, UUID darkStoreId) {
        log.debug("Fetching stock details - ProductId: {}, DarkStoreId: {}", productId, darkStoreId);
        Stock stock = findStock(productId, darkStoreId);
        log.debug("Stock retrieved - Quantity: {}, Reserved: {}, Available: {}", 
                stock.getQuantity(), stock.getReserved(), (stock.getQuantity() - stock.getReserved()));
        return toResponse(stock);
    }

    @Override
    @Transactional(readOnly = true)
    public StockAvailabilityResponse checkAvailability(String productId, UUID darkStoreId) {
        log.debug("Checking stock availability - ProductId: {}, DarkStoreId: {}", productId, darkStoreId);
        // Projection — only loads quantity + reserved, no full entity hydration
        StockAvailability stockAvailability = stockRepository.findStockAvailabilityByProductIdAndDarkStoreId(productId, darkStoreId)
                .orElseThrow(() -> {
                    log.error("Stock availability lookup failed - ProductId: {}, DarkStoreId: {}", 
                            productId, darkStoreId);
                    return new ResourceNotFoundException(
                            "Stock not found for product: " + productId + " in store: " + darkStoreId);
                });

        log.debug("Stock availability confirmed - Available: {}, Reserved: {}, Total: {}", 
                stockAvailability.getAvailable(), stockAvailability.getReserved(), stockAvailability.getQuantity());
        return new StockAvailabilityResponse(
                stockAvailability.getId(),
                stockAvailability.getQuantity(),
                stockAvailability.getReserved(),
                stockAvailability.getAvailable()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BulkAvailabilityResponse checkBulkAvailability(List<String> productIds, UUID darkStoreId) {
        log.info("Checking bulk stock availability - ProductIds: {}, DarkStoreId: {}", productIds, darkStoreId);

        List<String> normalizedProductIds = productIds == null
                ? List.of()
                : productIds.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .distinct()
                .toList();

        if (normalizedProductIds.isEmpty()) {
            log.info("Bulk stock availability request has no valid product IDs - DarkStoreId: {}", darkStoreId);
            return new BulkAvailabilityResponse(List.of());
        }

        List<StockAvailabilityResponse> availabilities = stockRepository
                .findBulkStockAvailabilityByProductIdsAndDarkStoreId(normalizedProductIds, darkStoreId)
                .stream()
                .map(stockAvailability -> new StockAvailabilityResponse(
                        stockAvailability.getId(),
                        stockAvailability.getQuantity(),
                        stockAvailability.getReserved(),
                        stockAvailability.getAvailable()
                ))
                .toList();

        log.info("Bulk stock availability retrieved - Available products: {}", availabilities.size());
        return new BulkAvailabilityResponse(availabilities);
    }

    @Override
    @Transactional
    public void addStock(String productId, UUID darkStoreId, StockAdjustRequest request) {
        log.info("Adding stock (inward) - ProductId: {}, DarkStoreId: {}, AddQuantity: {}", 
                productId, darkStoreId, request.quantity());
        int updated = stockRepository.addStock(productId, darkStoreId, request.quantity());
        if (updated == 0) {
            log.error("Add stock operation failed - Stock not found: ProductId: {}, DarkStoreId: {}", 
                    productId, darkStoreId);
            throw new ResourceNotFoundException(
                    "Stock not found for product: " + productId + " in store: " + darkStoreId);
        }
        log.info("Stock added successfully - ProductId: {}, AddedQuantity: {}", productId, request.quantity());
    }

    @Override
    @Transactional
    public void reserveStock(String productId, UUID darkStoreId, int quantity) {
        log.info("Reserving stock for checkout - ProductId: {}, DarkStoreId: {}, ReserveQuantity: {}", 
                productId, darkStoreId, quantity);
        
        if (quantity <= 0) {
            log.error("Invalid quantity for reservation - ProductId: {}, Quantity: {}", productId, quantity);
            throw new IllegalArgumentException("Quantity must be positive");
        }
        
        // Atomic UPDATE — increments reserved only if (quantity - reserved) >= qty
        // Prevents phantom stock: if two checkouts race, only one wins
        int updated = stockRepository.reserveStock(productId, darkStoreId, quantity);
        if (updated == 0) {
            log.warn("Insufficient stock for reservation - ProductId: {}, DarkStoreId: {}, RequestedQuantity: {}", 
                    productId, darkStoreId, quantity);
            throw new InsufficientStockException(
                    "Insufficient available stock for product: " + productId +
                    " in store: " + darkStoreId + ". Requested: " + quantity);
        }
        log.info("Stock reserved successfully - ProductId: {}, ReservedQuantity: {}", productId, quantity);
    }

    @Override
    @Transactional
    public void commitStock(String productId, UUID darkStoreId, int quantity) {
        log.info("Committing stock on payment success - ProductId: {}, DarkStoreId: {}, CommitQuantity: {}", 
                productId, darkStoreId, quantity);
        
        if (quantity <= 0) {
            log.error("Invalid quantity for commit - ProductId: {}, Quantity: {}", productId, quantity);
            throw new IllegalArgumentException("Quantity must be positive");
        }
        
        // Deducts quantity + releases reservation atomically
        int updated = stockRepository.commitStock(productId, darkStoreId, quantity);
        if (updated == 0) {
            log.error("Commit failed - Insufficient reserved stock: ProductId: {}, DarkStoreId: {}, RequestedQuantity: {}", 
                    productId, darkStoreId, quantity);
            throw new InsufficientStockException(
                    "Commit failed — insufficient reserved stock for product: " + productId);
        }
        log.info("Stock committed successfully - ProductId: {}, CommittedQuantity: {}", productId, quantity);
    }

    @Override
    @Transactional
    public void releaseStock(String productId, UUID darkStoreId, int quantity) {
        log.info("Releasing reserved stock (order cancelled) - ProductId: {}, DarkStoreId: {}, ReleaseQuantity: {}", 
                productId, darkStoreId, quantity);
        
        if (quantity <= 0) {
            log.error("Invalid quantity for release - ProductId: {}, Quantity: {}", productId, quantity);
            throw new IllegalArgumentException("Quantity must be positive");
        }
        
        // Release reservation on payment failure / order cancel
        int updated = stockRepository.releaseStock(productId, darkStoreId, quantity);
        if (updated == 0) {
            log.error("Release failed - No reservation found: ProductId: {}, DarkStoreId: {}", 
                    productId, darkStoreId);
            throw new InsufficientStockException(
                    "Release failed — no reservation found for product: " + productId);
        }
        log.info("Stock released successfully - ProductId: {}, ReleasedQuantity: {}", productId, quantity);
    }

    @Override
    @Transactional
    public void decreaseStock(String productId, UUID darkStoreId, StockAdjustRequest request) {
        int qty = request.quantity();
        log.info("Decreasing stock (damaged goods) - ProductId: {}, DarkStoreId: {}, DecreaseQuantity: {}", 
                productId, darkStoreId, qty);
        
        if (qty <= 0) {
            log.error("Invalid quantity for decrease - ProductId: {}, Quantity: {}", productId, qty);
            throw new IllegalArgumentException("Quantity must be positive");
        }
        
        int updated = stockRepository.decreaseStock(productId, darkStoreId, qty);
        if (updated == 0) {
            log.error("Decrease failed - Insufficient available stock: ProductId: {}, DarkStoreId: {}, RequestedQuantity: {}", 
                    productId, darkStoreId, qty);
            throw new InsufficientStockException(
                    "Insufficient available stock to decrease for product: " + productId +
                    " in store: " + darkStoreId + ". Requested: " + qty);
        }
        log.info("Stock decreased successfully - ProductId: {}, DecreasedQuantity: {}", productId, qty);
    }

    @Override
    @Transactional
    public void reserveBulkStock(BulkReserveRequest request) {
        UUID darkStoreId = request.darkStoreId();
        List<BulkReserveRequest.ReserveItem> items = request.items();

        log.info("reserveBulkStock - darkStore={}, itemCount={}", darkStoreId, items.size());

        for (BulkReserveRequest.ReserveItem item : items) {
            String productId = item.productId();
            int quantity     = item.quantity();

            // Same atomic UPDATE as single reserveStock — wins only if available >= quantity
            int updated = stockRepository.reserveStock(productId, darkStoreId, quantity);
            if (updated == 0) {
                log.warn("reserveBulkStock - insufficient stock for product={}, qty={} — rolling back all", productId, quantity);
                // @Transactional rolls back all reservations made so far
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + productId +
                        " in store: " + darkStoreId +
                        ". Requested: " + quantity);
            }

            log.debug("reserveBulkStock - reserved product={}, qty={}", productId, quantity);
        }

        log.info("reserveBulkStock - all {} items reserved successfully for darkStore={}", items.size(), darkStoreId);
    }

    @Override
    @Transactional
    public void releaseBulkStock(BulkReleaseRequest request) {
        UUID darkStoreId = request.darkStoreId();
        List<BulkReleaseRequest.ReleaseItem> items = request.items();

        log.info("releaseBulkStock - darkStore={}, itemCount={}", darkStoreId, items.size());

        for (BulkReleaseRequest.ReleaseItem item : items) {
            String productId = item.productId();
            int quantity     = item.quantity();

            // Same atomic UPDATE as single releaseStock — decrements reserved only if reserved >= quantity
            int updated = stockRepository.releaseStock(productId, darkStoreId, quantity);
            if (updated == 0) {
                log.error("releaseBulkStock - release failed for product={}, qty={} — rolling back all", productId, quantity);
                // @Transactional rolls back all releases made so far
                throw new InsufficientStockException(
                        "Release failed — no reservation found for product: " + productId +
                        " in store: " + darkStoreId);
            }

            log.debug("releaseBulkStock - released product={}, qty={}", productId, quantity);
        }

        log.info("releaseBulkStock - all {} items released successfully for darkStore={}", items.size(), darkStoreId);
    }

    @Override
    @Transactional
    public void commitBulkStock(BulkCommitRequest request) {
        UUID darkStoreId = request.darkStoreId();
        List<BulkCommitRequest.CommitItem> items = request.items();

        log.info("commitBulkStock - darkStore={}, itemCount={}", darkStoreId, items.size());

        for (BulkCommitRequest.CommitItem item : items) {
            String productId = item.productId();
            int quantity     = item.quantity();

            // Same atomic UPDATE as single commitStock — deducts quantity + releases reservation
            int updated = stockRepository.commitStock(productId, darkStoreId, quantity);
            if (updated == 0) {
                log.error("commitBulkStock - commit failed for product={}, qty={} — rolling back all", productId, quantity);
                // @Transactional rolls back all commits made so far
                throw new InsufficientStockException(
                        "Commit failed — insufficient reserved stock for product: " + productId +
                        " in store: " + darkStoreId);
            }

            log.debug("commitBulkStock - committed product={}, qty={}", productId, quantity);
        }

        log.info("commitBulkStock - all {} items committed successfully for darkStore={}", items.size(), darkStoreId);
    }

    // helpers
    private Stock findStock(String productId, UUID darkStoreId) {
        log.debug("Finding stock entity - ProductId: {}, DarkStoreId: {}", productId, darkStoreId);
        return stockRepository.findByDarkStoreIdAndProductId(darkStoreId, productId)
                .orElseThrow(() -> {
                    log.error("Stock entity not found - ProductId: {}, DarkStoreId: {}", productId, darkStoreId);
                    return new ResourceNotFoundException(
                            "Stock not found for product: " + productId + " in store: " + darkStoreId);
                });
    }

    private StockResponse toResponse(Stock stock) {
        return new StockResponse(
                stock.getId(),
                stock.getProductId(),
                stock.getDarkStoreId(),
                stock.getQuantity(),
                stock.getReserved(),
                stock.getQuantity() - stock.getReserved(),   // available
                stock.getUpdatedAt()
        );
    }
}
