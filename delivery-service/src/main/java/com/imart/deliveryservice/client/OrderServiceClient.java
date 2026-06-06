package com.imart.deliveryservice.client;

import com.imart.deliveryservice.dto.OrderDetailsResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "order-service")
public interface OrderServiceClient {

    // Fetches order details including addressSnapshot for rider context
    @GetMapping("/api/v1/orders/{orderId}")
    OrderDetailsResponse getOrder(@PathVariable String orderId);
}