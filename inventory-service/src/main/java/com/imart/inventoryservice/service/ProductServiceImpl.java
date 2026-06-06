package com.imart.inventoryservice.service;

import com.imart.inventoryservice.dto.BulkProductResponse;
import com.imart.inventoryservice.dto.ProductRequest;
import com.imart.inventoryservice.dto.ProductResponse;
import com.imart.inventoryservice.entity.Product;
import com.imart.inventoryservice.exception.ResourceNotFoundException;
import com.imart.inventoryservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    public ProductResponse createProduct(
            ProductRequest request
    ) {
        String productId = UUID.randomUUID().toString();
        log.info("Creating new product - ProductId: {}, Name: {}, Category: {}, Price: {}", 
                productId, request.name(), request.category(), request.price());
        
        try {
            Product product = Product.builder()
                    .id(productId)   // deterministic UUID as MongoDB _id
                    .name(request.name())
                    .description(request.description())
                    .category(request.category())
                    .imageUrl(request.imageUrl())
                    .price(request.price())
                    .unit(request.unit())
                    .build();

            Product savedProduct = productRepository.save(product);
            log.info("Product created successfully - ProductId: {}, Name: {}", savedProduct.getId(), savedProduct.getName());
            return mapToResponse(savedProduct);
        } catch (Exception e) {
            log.error("Error creating product - ProductId: {}, Name: {} - Error: {}", 
                    productId, request.name(), e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public List<Product> getAllProducts(
            String category
    ) {
        if (category != null && !category.isBlank()) {
            log.debug("Fetching all products for category: {}", category);
            List<Product> products = productRepository.findByCategory(category);
            log.debug("Retrieved {} products from category: {}", products.size(), category);
            return products;
        }
        
        log.debug("Fetching all products without category filter");
        List<Product> allProducts = productRepository.findAll();
        log.debug("Retrieved {} products total", allProducts.size());
        return allProducts;
    }

    @Override
    public ProductResponse getProductById(
            String id
    ) {
        log.debug("Fetching product by ID: {}", id);
        try {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> {
                        log.warn("Product not found - ProductId: {}", id);
                        return new ResourceNotFoundException("Product not found with id: " + id);
                    });
            log.debug("Product retrieved successfully - ProductId: {}, Name: {}", id, product.getName());
            return mapToResponse(product);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error fetching product - ProductId: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public BulkProductResponse getProductsByIds(
            List<String> ids
    ) {
        log.debug("Fetching products by IDs: {}", ids);
        try {
            List<Product> products = productRepository.findAllById(ids);
            log.debug("Retrieved {} products for IDs: {}", products.size(), ids);
            List<ProductResponse> responses = products.stream()
                    .map(this::mapToResponse)
                    .toList();
            return new BulkProductResponse(responses);
        } catch (Exception e) {
            log.error("Error fetching products by IDs: {} - Error: {}", ids, e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public ProductResponse updateProduct(
            String id,
            ProductRequest request
    ) {
        log.info("Updating product - ProductId: {}, NewName: {}, NewCategory: {}", 
                id, request.name(), request.category());
        
        try {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> {
                        log.error("Product not found for update - ProductId: {}", id);
                        return new ResourceNotFoundException("Product not found with id: " + id);
                    });

            product.setName(request.name());
            product.setDescription(request.description());
            product.setCategory(request.category());
            product.setImageUrl(request.imageUrl());
            product.setPrice(request.price());
            product.setUnit(request.unit());

            Product updatedProduct = productRepository.save(product);
            log.info("Product updated successfully - ProductId: {}, Name: {}, Price: {}", 
                    updatedProduct.getId(), updatedProduct.getName(), updatedProduct.getPrice());
            return mapToResponse(updatedProduct);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating product - ProductId: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public void deleteProduct(
            String id
    ) {
        log.info("Deleting product - ProductId: {}", id);
        
        try {
            if (!productRepository.existsById(id)) {
                log.error("Product not found for deletion - ProductId: {}", id);
                throw new ResourceNotFoundException("Product not found with id: " + id);
            }
            productRepository.deleteById(id);
            log.info("Product deleted successfully - ProductId: {}", id);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error deleting product - ProductId: {} - Error: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    private ProductResponse mapToResponse(
            Product product
    ) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getCategory(),
                product.getImageUrl(),
                product.getPrice(),
                product.getUnit()
        );
    }
}
