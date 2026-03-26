package com.example.pagination.controller;

import com.example.pagination.dto.PagedResponse;
import com.example.pagination.dto.ProductRequest;
import com.example.pagination.dto.ProductResponse;
import com.example.pagination.exception.GlobalExceptionHandler.ErrorResponse;
import com.example.pagination.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog APIs with pagination and sorting")
public class ProductController {

    private final ProductService productService;

    // -----------------------------------------------------------------------
    // GET /api/v1/products  — list all products (paginated + sortable)
    // -----------------------------------------------------------------------

    @GetMapping
    @Operation(
        summary = "List all products",
        description = """
            Returns a paginated, sortable list of all products.
            
            **Pagination parameters:**
            - `page` — zero-based page number (default: 0)
            - `size` — page size (default: 10, max: 100)
            - `sort` — sort expression: `field,direction` (e.g. `price,desc` or `name,asc`)
            
            **Multiple sort fields** are supported by repeating the `sort` parameter:
            `?sort=category,asc&sort=price,desc`
            """)
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Successfully retrieved paged product list"),
        @ApiResponse(responseCode = "400", description = "Invalid pagination or sort parameters",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<PagedResponse<ProductResponse>> getAllProducts(
            @ParameterObject
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return ResponseEntity.ok(productService.getAllProducts(pageable));
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/{id}
    // -----------------------------------------------------------------------

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID", description = "Retrieves a single product by its unique identifier")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Product found"),
        @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ProductResponse> getProductById(
            @Parameter(description = "Product ID", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    // -----------------------------------------------------------------------
    // POST /api/v1/products
    // -----------------------------------------------------------------------

    @PostMapping
    @Operation(summary = "Create a new product", description = "Creates a new product and returns the created resource")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Product created successfully"),
        @ApiResponse(responseCode = "400", description = "Validation error",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(request));
    }

    // -----------------------------------------------------------------------
    // PUT /api/v1/products/{id}
    // -----------------------------------------------------------------------

    @PutMapping("/{id}")
    @Operation(summary = "Update a product", description = "Fully replaces an existing product with the provided data")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Product updated successfully"),
        @ApiResponse(responseCode = "400", description = "Validation error",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ProductResponse> updateProduct(
            @Parameter(description = "Product ID", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    // -----------------------------------------------------------------------
    // DELETE /api/v1/products/{id}
    // -----------------------------------------------------------------------

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product", description = "Permanently deletes a product by its ID")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Product deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> deleteProduct(
            @Parameter(description = "Product ID", example = "1")
            @PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/search  — multi-filter search
    // -----------------------------------------------------------------------

    @GetMapping("/search")
    @Operation(
        summary = "Search and filter products",
        description = """
            Advanced search endpoint supporting multiple optional filters combined with full pagination and sorting.
            All filter parameters are optional; omitting all returns every product (paginated).
            
            **Examples:**
            - `?keyword=laptop&sort=price,asc` — laptops sorted cheapest first
            - `?category=Electronics&active=true&minPrice=500&maxPrice=2000&page=0&size=5`
            - `?keyword=pro&sort=name,asc&sort=price,desc` — multi-field sort
            """)
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Search results returned successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid filter or pagination parameters",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<PagedResponse<ProductResponse>> searchProducts(
            @Parameter(description = "Keyword to search in name or description", example = "laptop")
            @RequestParam(required = false) String keyword,

            @Parameter(description = "Filter by category", example = "Electronics")
            @RequestParam(required = false) String category,

            @Parameter(description = "Filter by active status", example = "true")
            @RequestParam(required = false) Boolean active,

            @Parameter(description = "Minimum price (inclusive)", example = "100.00")
            @RequestParam(required = false) BigDecimal minPrice,

            @Parameter(description = "Maximum price (inclusive)", example = "2000.00")
            @RequestParam(required = false) BigDecimal maxPrice,

            @ParameterObject
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return ResponseEntity.ok(
                productService.searchProducts(keyword, category, active, minPrice, maxPrice, pageable));
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/category/{category}
    // -----------------------------------------------------------------------

    @GetMapping("/category/{category}")
    @Operation(
        summary = "List products by category",
        description = "Returns all products belonging to the specified category, paginated and sortable")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Products retrieved successfully")
    })
    public ResponseEntity<PagedResponse<ProductResponse>> getProductsByCategory(
            @Parameter(description = "Category name", example = "Electronics")
            @PathVariable String category,

            @ParameterObject
            @PageableDefault(size = 10, sort = "name", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return ResponseEntity.ok(productService.getProductsByCategory(category, pageable));
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/price-range
    // -----------------------------------------------------------------------

    @GetMapping("/price-range")
    @Operation(
        summary = "List products by price range",
        description = "Returns products whose price falls within [minPrice, maxPrice], paginated and sortable")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Products retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid price range",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<PagedResponse<ProductResponse>> getProductsByPriceRange(
            @Parameter(description = "Minimum price (inclusive)", example = "100.00")
            @RequestParam(required = false) BigDecimal minPrice,

            @Parameter(description = "Maximum price (inclusive)", example = "1000.00")
            @RequestParam(required = false) BigDecimal maxPrice,

            @ParameterObject
            @PageableDefault(size = 10, sort = "price", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return ResponseEntity.ok(productService.getProductsByPriceRange(minPrice, maxPrice, pageable));
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/categories
    // -----------------------------------------------------------------------

    @GetMapping("/categories")
    @Operation(
        summary = "List all distinct categories",
        description = "Returns a sorted list of all distinct product categories (not paginated)")
    @ApiResponse(responseCode = "200", description = "Categories retrieved successfully")
    public ResponseEntity<List<String>> getAllCategories() {
        return ResponseEntity.ok(productService.getAllCategories());
    }
}
