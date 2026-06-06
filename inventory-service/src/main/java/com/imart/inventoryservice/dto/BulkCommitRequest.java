package com.imart.inventoryservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record BulkCommitRequest(

        @NotNull(message = "darkStoreId is required")
        UUID darkStoreId,

        @NotEmpty(message = "items must not be empty")
        List<CommitItem> items
) {
    public record CommitItem(

            @NotBlank(message = "productId is required")
            String productId,

            @Min(value = 1, message = "quantity must be at least 1")
            int quantity
    ) {}
}
