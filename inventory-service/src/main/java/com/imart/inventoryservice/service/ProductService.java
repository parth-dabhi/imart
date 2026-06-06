package com.imart.inventoryservice.service;

import com.imart.inventoryservice.dto.BulkProductResponse;
import com.imart.inventoryservice.dto.ProductRequest;
import com.imart.inventoryservice.dto.ProductResponse;
import com.imart.inventoryservice.entity.Product;
import java.util.List;

public interface ProductService {
    ProductResponse createProduct(ProductRequest request);
    List<Product> getAllProducts(String category);
    ProductResponse getProductById(String id);
    BulkProductResponse getProductsByIds(List<String> ids);
    ProductResponse updateProduct(String id, ProductRequest request);
    void deleteProduct(String id);
}
