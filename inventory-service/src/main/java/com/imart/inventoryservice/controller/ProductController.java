package com.imart.inventoryservice.controller;

import com.imart.inventoryservice.dto.BulkProductResponse;
import com.imart.inventoryservice.dto.ProductRequest;
import com.imart.inventoryservice.dto.ProductResponse;
import com.imart.inventoryservice.entity.Product;
import com.imart.inventoryservice.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request
    ) {
        log.info("Creating new product with name: {} in category: {}", request.name(), request.category());
        try {
            ProductResponse response = productService.createProduct(request);
            log.info("Product created successfully with ID: {} - Name: {}, Price: {}", 
                    response.id(), response.name(), response.price());
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (Exception e) {
            log.error("Error creating product with name: {} - Error: {}", request.name(), e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts(
            @RequestParam(required = false) String category
    ) {
        log.debug("Fetching all products{}", category != null ? " for category: " + category : "");
        try {
            List<Product> products = productService.getAllProducts(category);
            log.debug("Retrieved {} products{}", products.size(), category != null ? " from category: " + category : "");
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            log.error("Error fetching products - Error: {}", e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable String id
    ) {
        log.debug("Fetching product with ID: {}", id);
        try {
            ProductResponse response = productService.getProductById(id);
            log.debug("Product retrieved successfully - ID: {}, Name: {}, Price: {}", 
                    response.id(), response.name(), response.price());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.warn("Product not found with ID: {} - Error: {}", id, e.getMessage());
            throw e;
        }
    }

    @GetMapping("/bulk")
    public ResponseEntity<BulkProductResponse> getProductsByIds(
            @RequestParam List<String> ids
    ) {
        log.debug("Fetching products in bulk for IDs: {}", ids);
        try {
            BulkProductResponse bulkResponse = productService.getProductsByIds(ids);
            return ResponseEntity.ok(bulkResponse);
        } catch (Exception e) {
            log.error("Error fetching products in bulk for IDs: {} - Error: {}", ids, e.getMessage(), e);
            throw e;
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable String id,
            @Valid @RequestBody ProductRequest request
    ) {
        log.info("Updating product with ID: {} - New name: {}, Category: {}", id, request.name(), request.category());
        try {
            ProductResponse response = productService.updateProduct(id, request);
            log.info("Product updated successfully - ID: {}, Name: {}, Price: {}", 
                    response.id(), response.name(), response.price());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error updating product with ID: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable String id
    ) {
        log.info("Deleting product with ID: {}", id);
        try {
            productService.deleteProduct(id);
            log.info("Product deleted successfully - ID: {}", id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            log.error("Error deleting product with ID: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }
}
