package com.imart.orderservice.client.dto;

import java.util.List;
import java.util.UUID;

public record BulkReserveRequest(
        UUID darkStoreId,
        List<Item> items
) {
    public record Item(String productId, int quantity) {}
}
