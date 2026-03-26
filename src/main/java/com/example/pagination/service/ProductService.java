package com.example.pagination.service;

import com.example.pagination.dto.PagedResponse;
import com.example.pagination.dto.ProductRequest;
import com.example.pagination.dto.ProductResponse;
import com.example.pagination.entity.Product;
import com.example.pagination.exception.ResourceNotFoundException;
import com.example.pagination.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    /**
     * Allowed sort fields whitelist — prevents injection of arbitrary JPQL/SQL columns.
     * This is a critical security and robustness practice for public-facing pageable APIs.
     */
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "price", "category", "stock", "createdAt", "updatedAt"
    );

    /**
     * Retrieves a paginated and sorted list of all products.
     *
     * @param pageable Spring Pageable carrying page number, size, and sort
     * @return PagedResponse wrapping the product list and pagination metadata
     */
    public PagedResponse<ProductResponse> getAllProducts(Pageable pageable) {
        validateSortFields(pageable);
        Page<ProductResponse> page = productRepository
                .findAll(pageable)
                .map(ProductResponse::fromEntity);
        return PagedResponse.of(page);
    }

    /**
     * Retrieves a single product by its ID.
     */
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        return ProductResponse.fromEntity(product);
    }

    /**
     * Creates a new product.
     */
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .category(request.getCategory())
                .stock(request.getStock())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();
        return ProductResponse.fromEntity(productRepository.save(product));
    }

    /**
     * Updates an existing product (full replacement).
     */
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setCategory(request.getCategory());
        product.setStock(request.getStock());
        product.setActive(request.getActive() != null ? request.getActive() : product.getActive());
        return ProductResponse.fromEntity(productRepository.save(product));
    }

    /**
     * Deletes a product by ID.
     */
    @Transactional
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product", id);
        }
        productRepository.deleteById(id);
    }

    /**
     * Returns paginated products filtered by category.
     */
    public PagedResponse<ProductResponse> getProductsByCategory(String category, Pageable pageable) {
        validateSortFields(pageable);
        Page<ProductResponse> page = productRepository
                .findByCategory(category, pageable)
                .map(ProductResponse::fromEntity);
        return PagedResponse.of(page);
    }

    /**
     * Returns paginated products filtered by active status.
     */
    public PagedResponse<ProductResponse> getProductsByStatus(Boolean active, Pageable pageable) {
        validateSortFields(pageable);
        Page<ProductResponse> page = productRepository
                .findByActive(active, pageable)
                .map(ProductResponse::fromEntity);
        return PagedResponse.of(page);
    }

    /**
     * Returns paginated products filtered by price range.
     */
    public PagedResponse<ProductResponse> getProductsByPriceRange(
            BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        validateSortFields(pageable);
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("minPrice must be less than or equal to maxPrice");
        }
        Page<ProductResponse> page = productRepository
                .findByPriceBetween(
                        minPrice != null ? minPrice : BigDecimal.ZERO,
                        maxPrice != null ? maxPrice : new BigDecimal("999999.99"),
                        pageable)
                .map(ProductResponse::fromEntity);
        return PagedResponse.of(page);
    }

    /**
     * Full-text search with optional filters: keyword, category, status, price range.
     * All parameters are optional; passing none returns all products (paginated).
     */
    public PagedResponse<ProductResponse> searchProducts(
            String keyword,
            String category,
            Boolean active,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable) {
        validateSortFields(pageable);
        Page<ProductResponse> page = productRepository
                .search(keyword, category, active, minPrice, maxPrice, pageable)
                .map(ProductResponse::fromEntity);
        return PagedResponse.of(page);
    }

    /**
     * Returns a list of distinct categories (unpaginated — typically a small set).
     */
    public List<String> getAllCategories() {
        return productRepository.findAll().stream()
                .map(Product::getCategory)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Validates that all requested sort fields are in the allowed whitelist.
     * Throws IllegalArgumentException for unknown fields to prevent injection.
     */
    private void validateSortFields(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                throw new IllegalArgumentException(
                        String.format("Invalid sort field '%s'. Allowed fields: %s",
                                order.getProperty(), ALLOWED_SORT_FIELDS));
            }
        });
    }
}
