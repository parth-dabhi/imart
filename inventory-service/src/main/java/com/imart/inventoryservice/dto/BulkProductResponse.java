package com.imart.inventoryservice.dto;

import java.util.List;

public record BulkProductResponse (
    List<ProductResponse>  products
) { }
