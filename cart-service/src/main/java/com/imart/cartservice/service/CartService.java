package com.imart.cartservice.service;

import com.imart.cartservice.dto.*;

public interface CartService {
    String addItem(String userId, AddToCartRequest request);
    String updateItem(String userId, String productId, UpdateCartItemRequest request);
    String removeItem(String userId, String productId);
    CartResponse getCart(String userId, String darkStoreId);
    void clearCart(String userId);
    String checkout(String userId, CheckoutRequest request);
}
