package com.imart.cartservice.controller;

import com.imart.cartservice.dto.*;
import com.imart.cartservice.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    /**
     * POST /api/v1/cart/{userId}/items
     * Add item to cart or update quantity if already exists.
     */
    @PostMapping("/{userId}/items")
    public ResponseEntity<String> addItem(
            @PathVariable String userId,
            @Valid @RequestBody AddToCartRequest request) {
        log.info("Adding item to cart - User: {}, Product: {}, Quantity: {}, DarkStore: {}", 
                userId, request.productId(), request.quantity(), request.darkStoreId());
        try {
            String result = cartService.addItem(userId, request);
            log.info("Item added successfully - User: {}, Product: {}", userId, request.productId());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error adding item to cart - User: {}, Product: {} - Error: {}", 
                    userId, request.productId(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * PUT /api/v1/cart/{userId}/items/{productId}
     * Update quantity of item in cart (quantity=0 removes item).
     */
    @PutMapping("/{userId}/items/{productId}")
    public ResponseEntity<String> updateItem(
            @PathVariable String userId,
            @PathVariable String productId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        log.info("Updating cart item - User: {}, Product: {}, NewQuantity: {}, DarkStore: {}", 
                userId, productId, request.quantity(), request.darkStoreId());
        try {
            String result = cartService.updateItem(userId, productId, request);
            log.info("Item updated successfully - User: {}, Product: {}, Quantity: {}", 
                    userId, productId, request.quantity());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error updating item - User: {}, Product: {} - Error: {}", 
                    userId, productId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * DELETE /api/v1/cart/{userId}/items/{productId}
     * Remove specific item from cart.
     */
    @DeleteMapping("/{userId}/items/{productId}")
    public ResponseEntity<String> removeItem(
            @PathVariable String userId,
            @PathVariable String productId) {
        log.info("Removing item from cart - User: {}, Product: {}", userId, productId);
        try {
            String result = cartService.removeItem(userId, productId);
            log.info("Item removed successfully - User: {}, Product: {}", userId, productId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error removing item from cart - User: {}, Product: {} - Error: {}", 
                    userId, productId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * GET /api/v1/cart/{userId}
     * Retrieve full cart details for user with availability check.
     */
    @GetMapping("/{userId}")
    public ResponseEntity<CartResponse> getCart(
            @PathVariable String userId,
            @RequestParam String darkStoreId
    ) {
        log.debug("Fetching cart - User: {}, DarkStore: {}", userId, darkStoreId);
        try {
            CartResponse response = cartService.getCart(userId, darkStoreId);
            log.debug("Cart retrieved successfully - User: {}, TotalItems: {}, GrandTotal: {}", 
                    userId, response.totalItems(), response.grandTotal());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching cart - User: {}, DarkStore: {} - Error: {}", 
                    userId, darkStoreId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * DELETE /api/v1/cart/{userId}
     * Clear all items from cart.
     */
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> clearCart(
            @PathVariable String userId) {
        log.info("Clearing cart - User: {}", userId);
        try {
            cartService.clearCart(userId);
            log.info("Cart cleared successfully - User: {}", userId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.error("Error clearing cart - User: {} - Error: {}", userId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * POST /api/v1/cart/{userId}/checkout
     * Checkout and create order from cart.
     */
    @PostMapping("/{userId}/checkout")
    public ResponseEntity<String> checkout(
            @PathVariable String userId,
            @Valid @RequestBody CheckoutRequest request) {
        log.info("Checkout initiated - User: {}, DarkStore: {}, AddressId: {}",
                userId, request.darkStoreId(), request.addressId());
        try {
            String result = cartService.checkout(userId, request);
            log.info("Checkout completed successfully - User: {}, OrderInitiated: true", userId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error during checkout - User: {} - Error: {}", 
                    userId, e.getMessage(), e);
            throw e;
        }
    }
}
