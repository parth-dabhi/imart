package com.imart.cartservice.service;

import com.imart.cartservice.client.InventoryServiceClient;
import com.imart.cartservice.dto.*;
import com.imart.cartservice.entity.Cart;
import com.imart.cartservice.exception.*;
import com.imart.cartservice.kafka.CartEventPublisher;
import com.imart.cartservice.kafka.event.OrderInitiateEvent;
import com.imart.cartservice.repository.CartRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final InventoryServiceClient inventoryServiceClient;
    private final CartEventPublisher cartEventPublisher;

    @Override
    public String addItem(String userId, AddToCartRequest request) {
        log.info("addItem - user={}, product={}, qty={}, darkStore={}", userId, request.productId(), request.quantity(), request.darkStoreId());

        Cart cart = getOrCreateCart(userId);
        StockAvailabilityResponse stock =
                inventoryServiceClient.checkAvailability(request.productId(), request.darkStoreId());
        
        if (stock == null || stock.available() <= 0) {
            log.warn("addItem failed - out of stock: product={}, darkStore={}, available={}", request.productId(), request.darkStoreId(), stock != null ? stock.available() : 0);
            throw new OutOfStockException(request.productId());
        }

        // Current qty in cart for this product
        int currentQty = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(request.productId()))
                .mapToInt(Cart.CartItem::getQuantity)
                .findFirst().orElse(0);
        // currentQty determined above

        int newQty = currentQty + request.quantity();
        if (newQty > stock.available()) {
            log.warn("addItem failed - requested qty exceeds available: product={}, requested={}, available={}", request.productId(), newQty, stock.available());
            throw new OutOfStockException(
                    "Only " + stock.available() + " units available for product: " + request.productId());
        }
        updateCartItem(cart, request.productId(), newQty);
        cartRepository.save(cart);
        log.info("addItem successful - user={}, product={}, qty={}", userId, request.productId(), newQty);

        return "Item " + request.productId() + " added/updated in cart with quantity: " + newQty;
    }

    @Override
    public String updateItem(String userId, String productId, UpdateCartItemRequest request) {
        log.info("updateItem - user={}, product={}, qty={}", userId, productId, request.quantity());

        // quantity = 0 means remove
        if (request.quantity() == 0) {
            return removeItem(userId, productId);
        }

        // fetch cart
        Cart cart = cartRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("Cart not found - User: {}", userId);
                    return new CartNotFoundException(userId);
                });
        // Check item exists
        boolean exists = cart.getItems().stream().anyMatch(i -> i.getProductId().equals(productId));
        if (!exists) {
            log.warn("updateItem failed - item not in cart: user={}, product={}", userId, productId);
            throw new CartNotFoundException("Item not found in cart: " + productId);
        }
        StockAvailabilityResponse stock =
                inventoryServiceClient.checkAvailability(productId, request.darkStoreId());
        if (stock == null || request.quantity() > stock.available()) {
            log.warn("updateItem failed - insufficient stock: product={}, requested={}, available={}", productId, request.quantity(), stock != null ? stock.available() : 0);
            throw new OutOfStockException("Only " + (stock != null ? stock.available() : 0) + " units available");
        }

        updateCartItem(cart, productId, request.quantity());
        cartRepository.save(cart);
        log.info("updateItem successful - user={}, product={}, qty={}", userId, productId, request.quantity());

        return "Item " + productId + " updated in cart with quantity: " + request.quantity();
    }

    @Override
    public String removeItem(String userId, String productId) {
        log.info("removeItem - user={}, product={}", userId, productId);

        Cart cart = cartRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("Cart not found for removal - User: {}", userId);
                    return new CartNotFoundException(userId);
                });
        int itemCountBefore = cart.getItems().size();
        cart.getItems().removeIf(i -> i.getProductId().equals(productId));
        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
        
        log.info("removeItem successful - user={}, product={}, before={}, after={}", userId, productId, itemCountBefore, cart.getItems().size());

        return "Item " + productId + " removed from cart.";
    }

    @Override
    public CartResponse getCart(String userId, String darkStoreId) {
        log.info("getCart - user={}, darkStore={}", userId, darkStoreId);

        Cart cart = cartRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("Cart not found - User: {}", userId);
                    return new CartNotFoundException(userId);
                });
        CartResponse response = buildCartResponse(userId, darkStoreId, cart);
        log.info("getCart successful - user={}, totalItems={}, grandTotal={}", userId, response.totalItems(), response.grandTotal());
        
        return response;
    }

    @Override
    public void clearCart(String userId) {
        cartRepository.findById(userId).ifPresentOrElse(
            cart -> {
                int itemCountBeforeClear = cart.getItems().size();
                cart.getItems().clear();
                cart.setUpdatedAt(LocalDateTime.now());
                cartRepository.save(cart);
                log.info("clearCart - user={}, itemsCleared={}", userId, itemCountBeforeClear);
            },
            () -> log.warn("clearCart - not found: user={}", userId)
        );
    }

    @Override
    public String checkout(String userId, CheckoutRequest request) {
        log.info("checkout - user={}, darkStore={}", userId, request.darkStoreId());

        Cart cart = cartRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("Cart not found for checkout - User: {}", userId);
                    return new CartNotFoundException(userId);
                });

        if (cart.getItems().isEmpty()) {
            log.warn("checkout failed - cart empty: user={}", userId);
            throw new CartEmptyException(userId);
        }

        List<String> productIds = cart.getItems().stream()
                .map(Cart.CartItem::getProductId)
                .toList();

        // Single bulk call for stock availability
        BulkAvailabilityRequest bulkRequest = new BulkAvailabilityRequest(
                UUID.fromString(request.darkStoreId()),
                productIds
        );
        BulkAvailabilityResponse bulkResponse = inventoryServiceClient.checkBulkAvailability(bulkRequest);
        log.debug("bulk availabilities size={}", bulkResponse.availabilities().size());

        // Build productId -> StockAvailabilityResponse map for O(1) lookup
        Map<String, StockAvailabilityResponse> stockMap = new HashMap<>();
        for (int i = 0; i < productIds.size() && i < bulkResponse.availabilities().size(); i++) {
            stockMap.put(productIds.get(i), bulkResponse.availabilities().get(i));
        }

        // Single bulk call for product details
        BulkProductResponse bulkProducts = inventoryServiceClient.getProductsByIds(productIds);
        log.debug("bulk products size={}", bulkProducts.products().size());

        // Build productId -> ProductResponse map for O(1) lookup
        Map<String, ProductResponse> productMap = new HashMap<>();
        for (ProductResponse p : bulkProducts.products()) {
            productMap.put(p.id(), p);
        }

        List<OrderInitiateEvent.OrderItem> orderItems = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (Cart.CartItem item : cart.getItems()) {
            StockAvailabilityResponse stock = stockMap.get(item.getProductId());

            if (stock == null || stock.available() < item.getQuantity()) {
                log.warn("checkout failed - insufficient stock: product={}, requested={}, available={}",
                        item.getProductId(), item.getQuantity(), stock != null ? stock.available() : 0);
                throw new OutOfStockException(
                        "Insufficient stock for product: " + item.getProductId() +
                                " — available: " + (stock != null ? stock.available() : 0) +
                                ", requested: " + item.getQuantity());
            }
            log.debug("stock ok for product={}, available={}", item.getProductId(), stock.available());

            ProductResponse product = productMap.get(item.getProductId());
            if (product == null) {
                log.error("checkout failed - product not found in bulk response: product={}", item.getProductId());
                throw new CartNotFoundException("Product not found: " + item.getProductId());
            }

            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(item.getQuantity()));
            grandTotal = grandTotal.add(lineTotal);

            orderItems.add(new OrderInitiateEvent.OrderItem(
                    item.getProductId(),
                    item.getQuantity(),
                    product.price(),
                    lineTotal
            ));
        }

        log.info("checkout ready - user={}, items={}, grandTotal={}", userId, orderItems.size(), grandTotal);
        OrderInitiateEvent event = new OrderInitiateEvent(
                userId,
                request.darkStoreId(),
                request.addressId(),
                grandTotal,
                orderItems
        );

        log.debug("publishing order.initiate for user={}", userId);
        cartEventPublisher.publishOrderInitiate(event);

        // Clear cart will be done after order is successfully created in Order Service (via Kafka event from Order Service)

        log.info("checkout published - user={}, items={}, grandTotal={}", userId, orderItems.size(), grandTotal);
        return "Order placed successfully. Track your order via Order Service.";
    }

    // helpers

    private Cart getOrCreateCart(String userId) {
        // get or create cart
        Cart cart = cartRepository.findById(userId).orElseGet(() -> {
            log.info("creating new cart for user={}", userId);
            Cart newCart = Cart.builder()
                    .userId(userId)
                    .items(new ArrayList<>())
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            Cart savedCart = cartRepository.save(newCart);
            log.info("new cart created user={}", savedCart.getUserId());
            return savedCart;
        });
        log.debug("returning cart user={}, items={}", userId, cart.getItems().size());
        return cart;
    }

    private void updateCartItem(
            Cart cart,
            String productId,
            int quantity
    ) {
        // update or add item quantity
        Optional<Cart.CartItem> existing = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst();

        if (existing.isPresent()) {
            existing.get().setQuantity(quantity);
        } else {
            cart.getItems().add(Cart.CartItem.builder()
                    .productId(productId)
                    .quantity(quantity)
                    .addedAt(LocalDateTime.now())
                    .build());
            log.debug("added cart item product={}, qty={}", productId, quantity);
        }
        cart.setUpdatedAt(LocalDateTime.now());
    }

    private CartResponse buildCartResponse(
            String userId,
            String darkStoreId,
            Cart cart
    ) {
        if (cart.getItems().isEmpty()) {
            return new CartResponse(userId, List.of(), BigDecimal.ZERO, 0);
        }

        List<String> productIds = cart.getItems().stream()
                .map(Cart.CartItem::getProductId)
                .toList();

        // Single bulk call for stock availability
        BulkAvailabilityRequest bulkRequest = new BulkAvailabilityRequest(
                java.util.UUID.fromString(darkStoreId),
                productIds
        );
        BulkAvailabilityResponse bulkResponse = inventoryServiceClient.checkBulkAvailability(bulkRequest);
        log.debug("getCart bulk availabilities size={}", bulkResponse.availabilities().size());

        // Build productId -> StockAvailabilityResponse map for O(1) lookup
        Map<String, StockAvailabilityResponse> stockMap = new HashMap<>();
        for (int i = 0; i < productIds.size() && i < bulkResponse.availabilities().size(); i++) {
            stockMap.put(productIds.get(i), bulkResponse.availabilities().get(i));
        }

        // Single bulk call for product details
        BulkProductResponse bulkProducts = inventoryServiceClient.getProductsByIds(productIds);
        log.debug("getCart bulk products size={}", bulkProducts.products().size());

        // Build productId -> ProductResponse map for O(1) lookup
        Map<String, ProductResponse> productMap = new HashMap<>();
        for (ProductResponse p : bulkProducts.products()) {
            productMap.put(p.id(), p);
        }

        List<CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;
        int totalItems = 0;

        for (Cart.CartItem item : cart.getItems()) {
            ProductResponse product = productMap.get(item.getProductId());
            StockAvailabilityResponse stock = stockMap.get(item.getProductId());

            if (product == null || stock == null) {
                log.warn("getCart - skipping item, missing product/stock data: product={}", item.getProductId());
                continue;
            }

            boolean isOutOfStock = stock.available() < item.getQuantity();
            if (isOutOfStock) {
                log.warn("getCart - item out of stock: product={}, available={}, cartQty={}",
                        item.getProductId(), stock.available(), item.getQuantity());
            }

            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(item.getQuantity()));
            grandTotal = grandTotal.add(lineTotal);
            totalItems += item.getQuantity();

            itemResponses.add(new CartItemResponse(product.id(), product.name(), item.getQuantity(), product.price(), lineTotal, isOutOfStock));
        }

        return new CartResponse(userId, itemResponses, grandTotal, totalItems);
    }
}
