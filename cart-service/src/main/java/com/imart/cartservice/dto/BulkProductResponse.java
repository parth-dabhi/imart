package com.imart.cartservice.dto;

import java.util.List;

public record BulkProductResponse (
        List<ProductResponse> products
) { }
