package com.imart.orderservice.service;

import com.imart.orderservice.dto.OrderResponse;

import java.util.List;
import java.util.UUID;

public interface OrderService {

    OrderResponse getOrder(UUID orderId);

    List<OrderResponse> getOrdersByUser(UUID userId);
}
