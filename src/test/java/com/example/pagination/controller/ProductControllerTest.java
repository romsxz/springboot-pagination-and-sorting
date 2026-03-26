package com.example.pagination.controller;

import com.example.pagination.dto.PagedResponse;
import com.example.pagination.dto.PagedResponse.PageMetadata;
import com.example.pagination.dto.ProductRequest;
import com.example.pagination.dto.ProductResponse;
import com.example.pagination.exception.GlobalExceptionHandler;
import com.example.pagination.exception.ResourceNotFoundException;
import com.example.pagination.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ProductController.class, GlobalExceptionHandler.class})
@EnableSpringDataWebSupport
@DisplayName("ProductController Integration Tests")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    private ProductResponse sampleResponse;
    private PagedResponse<ProductResponse> samplePagedResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = ProductResponse.builder()
                .id(1L)
                .name("MacBook Pro")
                .description("Apple M3 chip")
                .price(new BigDecimal("2499.99"))
                .category("Electronics")
                .stock(50)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        samplePagedResponse = PagedResponse.<ProductResponse>builder()
                .content(List.of(sampleResponse))
                .page(PageMetadata.builder()
                        .number(0)
                        .size(10)
                        .totalElements(1)
                        .totalPages(1)
                        .first(true)
                        .last(true)
                        .hasNext(false)
                        .hasPrevious(false)
                        .empty(false)
                        .build())
                .build();
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/v1/products")
    class GetAllProducts {

        @Test
        @DisplayName("Returns 200 with paged product list")
        void returns200WithPagedList() throws Exception {
            when(productService.getAllProducts(any(Pageable.class)))
                    .thenReturn(samplePagedResponse);

            mockMvc.perform(get("/api/v1/products")
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].name", is("MacBook Pro")))
                    .andExpect(jsonPath("$.page.totalElements", is(1)))
                    .andExpect(jsonPath("$.page.totalPages", is(1)))
                    .andExpect(jsonPath("$.page.first", is(true)))
                    .andExpect(jsonPath("$.page.last", is(true)));
        }

        @Test
        @DisplayName("Uses default pagination when no params provided")
        void usesDefaultPagination() throws Exception {
            when(productService.getAllProducts(any(Pageable.class)))
                    .thenReturn(samplePagedResponse);

            mockMvc.perform(get("/api/v1/products"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray());
        }
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/{id}
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/v1/products/{id}")
    class GetProductById {

        @Test
        @DisplayName("Returns 200 with product when found")
        void returns200WhenFound() throws Exception {
            when(productService.getProductById(1L)).thenReturn(sampleResponse);

            mockMvc.perform(get("/api/v1/products/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(1)))
                    .andExpect(jsonPath("$.name", is("MacBook Pro")))
                    .andExpect(jsonPath("$.price", is(2499.99)));
        }

        @Test
        @DisplayName("Returns 404 when product not found")
        void returns404WhenNotFound() throws Exception {
            when(productService.getProductById(99L))
                    .thenThrow(new ResourceNotFoundException("Product", 99L));

            mockMvc.perform(get("/api/v1/products/99"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status", is(404)))
                    .andExpect(jsonPath("$.message", containsString("99")));
        }
    }

    // -----------------------------------------------------------------------
    // POST /api/v1/products
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("POST /api/v1/products")
    class CreateProduct {

        @Test
        @DisplayName("Returns 201 with created product")
        void returns201OnSuccess() throws Exception {
            ProductRequest request = ProductRequest.builder()
                    .name("MacBook Pro")
                    .description("Apple M3 chip")
                    .price(new BigDecimal("2499.99"))
                    .category("Electronics")
                    .stock(50)
                    .active(true)
                    .build();

            when(productService.createProduct(any(ProductRequest.class)))
                    .thenReturn(sampleResponse);

            mockMvc.perform(post("/api/v1/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id", is(1)))
                    .andExpect(jsonPath("$.name", is("MacBook Pro")));
        }

        @Test
        @DisplayName("Returns 400 when required fields missing")
        void returns400OnValidationError() throws Exception {
            ProductRequest invalidRequest = ProductRequest.builder()
                    .description("Missing name, price, category, stock")
                    .build();

            mockMvc.perform(post("/api/v1/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status", is(400)))
                    .andExpect(jsonPath("$.fieldErrors").exists());
        }

        @Test
        @DisplayName("Returns 400 when price is negative")
        void returns400WhenPriceNegative() throws Exception {
            ProductRequest invalidRequest = ProductRequest.builder()
                    .name("Test Product")
                    .price(new BigDecimal("-10.00"))
                    .category("Electronics")
                    .stock(5)
                    .build();

            mockMvc.perform(post("/api/v1/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());
        }
    }

    // -----------------------------------------------------------------------
    // PUT /api/v1/products/{id}
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("PUT /api/v1/products/{id}")
    class UpdateProduct {

        @Test
        @DisplayName("Returns 200 with updated product")
        void returns200OnSuccess() throws Exception {
            ProductRequest request = ProductRequest.builder()
                    .name("MacBook Pro Updated")
                    .description("Updated")
                    .price(new BigDecimal("2299.99"))
                    .category("Electronics")
                    .stock(45)
                    .active(true)
                    .build();

            when(productService.updateProduct(eq(1L), any(ProductRequest.class)))
                    .thenReturn(sampleResponse);

            mockMvc.perform(put("/api/v1/products/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(1)));
        }

        @Test
        @DisplayName("Returns 404 when product not found for update")
        void returns404WhenNotFound() throws Exception {
            ProductRequest request = ProductRequest.builder()
                    .name("MacBook Pro")
                    .price(new BigDecimal("2499.99"))
                    .category("Electronics")
                    .stock(50)
                    .active(true)
                    .build();

            when(productService.updateProduct(eq(99L), any(ProductRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Product", 99L));

            mockMvc.perform(put("/api/v1/products/99")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }
    }

    // -----------------------------------------------------------------------
    // DELETE /api/v1/products/{id}
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("DELETE /api/v1/products/{id}")
    class DeleteProduct {

        @Test
        @DisplayName("Returns 204 on successful deletion")
        void returns204OnSuccess() throws Exception {
            doNothing().when(productService).deleteProduct(1L);

            mockMvc.perform(delete("/api/v1/products/1"))
                    .andExpect(status().isNoContent());

            verify(productService).deleteProduct(1L);
        }

        @Test
        @DisplayName("Returns 404 when product not found for deletion")
        void returns404WhenNotFound() throws Exception {
            doThrow(new ResourceNotFoundException("Product", 99L))
                    .when(productService).deleteProduct(99L);

            mockMvc.perform(delete("/api/v1/products/99"))
                    .andExpect(status().isNotFound());
        }
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/search
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/v1/products/search")
    class SearchProducts {

        @Test
        @DisplayName("Returns 200 with search results")
        void returns200WithResults() throws Exception {
            when(productService.searchProducts(
                    anyString(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                    .thenReturn(samplePagedResponse);

            mockMvc.perform(get("/api/v1/products/search")
                            .param("keyword", "MacBook")
                            .param("page", "0")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.page.totalElements", is(1)));
        }

        @Test
        @DisplayName("Returns 200 with all filters applied")
        void returns200WithAllFilters() throws Exception {
            when(productService.searchProducts(
                    any(), any(), any(), any(), any(), any(Pageable.class)))
                    .thenReturn(samplePagedResponse);

            mockMvc.perform(get("/api/v1/products/search")
                            .param("keyword", "MacBook")
                            .param("category", "Electronics")
                            .param("active", "true")
                            .param("minPrice", "1000")
                            .param("maxPrice", "3000"))
                    .andExpect(status().isOk());
        }
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/category/{category}
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/v1/products/category/{category}")
    class GetByCategory {

        @Test
        @DisplayName("Returns 200 with products for given category")
        void returns200WithCategoryProducts() throws Exception {
            when(productService.getProductsByCategory(eq("Electronics"), any(Pageable.class)))
                    .thenReturn(samplePagedResponse);

            mockMvc.perform(get("/api/v1/products/category/Electronics"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)));
        }
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/price-range
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/v1/products/price-range")
    class GetByPriceRange {

        @Test
        @DisplayName("Returns 200 with products in price range")
        void returns200WithPriceRangeProducts() throws Exception {
            when(productService.getProductsByPriceRange(any(), any(), any(Pageable.class)))
                    .thenReturn(samplePagedResponse);

            mockMvc.perform(get("/api/v1/products/price-range")
                            .param("minPrice", "1000")
                            .param("maxPrice", "3000"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)));
        }
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/products/categories
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /api/v1/products/categories")
    class GetCategories {

        @Test
        @DisplayName("Returns 200 with distinct categories list")
        void returns200WithCategories() throws Exception {
            when(productService.getAllCategories())
                    .thenReturn(List.of("Accessories", "Electronics", "Gaming"));

            mockMvc.perform(get("/api/v1/products/categories"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(3)))
                    .andExpect(jsonPath("$[0]", is("Accessories")))
                    .andExpect(jsonPath("$[1]", is("Electronics")))
                    .andExpect(jsonPath("$[2]", is("Gaming")));
        }
    }
}
