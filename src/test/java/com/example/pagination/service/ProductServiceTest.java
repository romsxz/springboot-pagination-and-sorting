package com.example.pagination.service;

import com.example.pagination.dto.PagedResponse;
import com.example.pagination.dto.ProductRequest;
import com.example.pagination.dto.ProductResponse;
import com.example.pagination.entity.Product;
import com.example.pagination.exception.ResourceNotFoundException;
import com.example.pagination.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .name("MacBook Pro")
                .description("Apple M3 chip laptop")
                .price(new BigDecimal("2499.99"))
                .category("Electronics")
                .stock(50)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sampleRequest = ProductRequest.builder()
                .name("MacBook Pro")
                .description("Apple M3 chip laptop")
                .price(new BigDecimal("2499.99"))
                .category("Electronics")
                .stock(50)
                .active(true)
                .build();
    }

    // -----------------------------------------------------------------------
    // Get All Products
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getAllProducts()")
    class GetAllProducts {

        @Test
        @DisplayName("Returns paged response with content and correct metadata")
        void returnsPagedResponse() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("id"));
            Page<Product> productPage = new PageImpl<>(List.of(sampleProduct), pageable, 1);

            when(productRepository.findAll(pageable)).thenReturn(productPage);

            PagedResponse<ProductResponse> result = productService.getAllProducts(pageable);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getPage().getTotalElements()).isEqualTo(1);
            assertThat(result.getPage().getTotalPages()).isEqualTo(1);
            assertThat(result.getPage().isFirst()).isTrue();
            assertThat(result.getPage().isLast()).isTrue();
            assertThat(result.getContent().get(0).getName()).isEqualTo("MacBook Pro");

            verify(productRepository).findAll(pageable);
        }

        @Test
        @DisplayName("Returns empty paged response when no products exist")
        void returnsEmptyPage() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("id"));
            Page<Product> emptyPage = new PageImpl<>(List.of(), pageable, 0);

            when(productRepository.findAll(pageable)).thenReturn(emptyPage);

            PagedResponse<ProductResponse> result = productService.getAllProducts(pageable);

            assertThat(result.getContent()).isEmpty();
            assertThat(result.getPage().getTotalElements()).isZero();
            assertThat(result.getPage().isEmpty()).isTrue();
        }

        @Test
        @DisplayName("Throws IllegalArgumentException for invalid sort field")
        void throwsForInvalidSortField() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("invalidField"));

            assertThatThrownBy(() -> productService.getAllProducts(pageable))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("invalidField");

            verify(productRepository, never()).findAll(any(Pageable.class));
        }

        @Test
        @DisplayName("Supports multi-field sorting")
        void supportsMultiFieldSort() {
            Sort multiSort = Sort.by(
                    Sort.Order.asc("category"),
                    Sort.Order.desc("price"));
            Pageable pageable = PageRequest.of(0, 10, multiSort);
            Page<Product> productPage = new PageImpl<>(List.of(sampleProduct), pageable, 1);

            when(productRepository.findAll(pageable)).thenReturn(productPage);

            PagedResponse<ProductResponse> result = productService.getAllProducts(pageable);

            assertThat(result.getContent()).hasSize(1);
            verify(productRepository).findAll(pageable);
        }
    }

    // -----------------------------------------------------------------------
    // Get Product By ID
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getProductById()")
    class GetProductById {

        @Test
        @DisplayName("Returns product response when product exists")
        void returnsProduct() {
            when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

            ProductResponse result = productService.getProductById(1L);

            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getName()).isEqualTo("MacBook Pro");
            assertThat(result.getPrice()).isEqualByComparingTo("2499.99");
            verify(productRepository).findById(1L);
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException when product does not exist")
        void throwsWhenNotFound() {
            when(productRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getProductById(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");

            verify(productRepository).findById(99L);
        }
    }

    // -----------------------------------------------------------------------
    // Create Product
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("createProduct()")
    class CreateProduct {

        @Test
        @DisplayName("Creates and returns the saved product")
        void createsProduct() {
            when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

            ProductResponse result = productService.createProduct(sampleRequest);

            assertThat(result.getName()).isEqualTo("MacBook Pro");
            assertThat(result.getCategory()).isEqualTo("Electronics");
            assertThat(result.getActive()).isTrue();
            verify(productRepository).save(any(Product.class));
        }

        @Test
        @DisplayName("Defaults active to true when null in request")
        void defaultsActiveToTrue() {
            sampleRequest.setActive(null);
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
                Product p = inv.getArgument(0);
                p.setId(2L);
                return p;
            });

            ProductResponse result = productService.createProduct(sampleRequest);

            assertThat(result.getActive()).isTrue();
        }
    }

    // -----------------------------------------------------------------------
    // Update Product
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("updateProduct()")
    class UpdateProduct {

        @Test
        @DisplayName("Updates and returns the modified product")
        void updatesProduct() {
            ProductRequest updateRequest = ProductRequest.builder()
                    .name("MacBook Pro Updated")
                    .description("Updated description")
                    .price(new BigDecimal("2299.99"))
                    .category("Electronics")
                    .stock(45)
                    .active(true)
                    .build();

            when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            ProductResponse result = productService.updateProduct(1L, updateRequest);

            assertThat(result.getName()).isEqualTo("MacBook Pro Updated");
            assertThat(result.getPrice()).isEqualByComparingTo("2299.99");
            verify(productRepository).findById(1L);
            verify(productRepository).save(any(Product.class));
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException when product not found for update")
        void throwsWhenNotFound() {
            when(productRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.updateProduct(99L, sampleRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");

            verify(productRepository, never()).save(any());
        }
    }

    // -----------------------------------------------------------------------
    // Delete Product
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("deleteProduct()")
    class DeleteProduct {

        @Test
        @DisplayName("Deletes existing product without throwing")
        void deletesProduct() {
            when(productRepository.existsById(1L)).thenReturn(true);
            doNothing().when(productRepository).deleteById(1L);

            assertThatCode(() -> productService.deleteProduct(1L)).doesNotThrowAnyException();

            verify(productRepository).existsById(1L);
            verify(productRepository).deleteById(1L);
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException when product does not exist for delete")
        void throwsWhenNotFound() {
            when(productRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> productService.deleteProduct(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");

            verify(productRepository, never()).deleteById(any());
        }
    }

    // -----------------------------------------------------------------------
    // Get Products By Category
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getProductsByCategory()")
    class GetProductsByCategory {

        @Test
        @DisplayName("Returns products filtered by category")
        void returnsCategoryProducts() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("name"));
            Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);

            when(productRepository.findByCategory("Electronics", pageable)).thenReturn(page);

            PagedResponse<ProductResponse> result =
                    productService.getProductsByCategory("Electronics", pageable);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getCategory()).isEqualTo("Electronics");
            verify(productRepository).findByCategory("Electronics", pageable);
        }
    }

    // -----------------------------------------------------------------------
    // Get Products By Status
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getProductsByStatus()")
    class GetProductsByStatus {

        @Test
        @DisplayName("Returns active products")
        void returnsActiveProducts() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("id"));
            Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);

            when(productRepository.findByActive(true, pageable)).thenReturn(page);

            PagedResponse<ProductResponse> result =
                    productService.getProductsByStatus(true, pageable);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getActive()).isTrue();
            verify(productRepository).findByActive(true, pageable);
        }
    }

    // -----------------------------------------------------------------------
    // Search Products
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("searchProducts()")
    class SearchProducts {

        @Test
        @DisplayName("Returns products matching keyword")
        void returnsMatchingProducts() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("id"));
            Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);

            when(productRepository.search(
                    eq("MacBook"), isNull(), isNull(), isNull(), isNull(), eq(pageable)))
                    .thenReturn(page);

            PagedResponse<ProductResponse> result =
                    productService.searchProducts("MacBook", null, null, null, null, pageable);

            assertThat(result.getContent()).hasSize(1);
            verify(productRepository).search("MacBook", null, null, null, null, pageable);
        }

        @Test
        @DisplayName("Returns all products when no filters applied")
        void returnsAllWhenNoFilters() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("id"));
            Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);

            when(productRepository.search(
                    isNull(), isNull(), isNull(), isNull(), isNull(), eq(pageable)))
                    .thenReturn(page);

            PagedResponse<ProductResponse> result =
                    productService.searchProducts(null, null, null, null, null, pageable);

            assertThat(result.getContent()).hasSize(1);
        }
    }

    // -----------------------------------------------------------------------
    // Price Range
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getProductsByPriceRange()")
    class GetProductsByPriceRange {

        @Test
        @DisplayName("Returns products within the specified price range")
        void returnsPriceRangeProducts() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("price"));
            Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);
            BigDecimal min = new BigDecimal("1000");
            BigDecimal max = new BigDecimal("3000");

            when(productRepository.findByPriceBetween(min, max, pageable)).thenReturn(page);

            PagedResponse<ProductResponse> result =
                    productService.getProductsByPriceRange(min, max, pageable);

            assertThat(result.getContent()).hasSize(1);
            verify(productRepository).findByPriceBetween(min, max, pageable);
        }

        @Test
        @DisplayName("Throws IllegalArgumentException when minPrice > maxPrice")
        void throwsWhenMinGreaterThanMax() {
            Pageable pageable = PageRequest.of(0, 10, Sort.by("price"));
            BigDecimal min = new BigDecimal("5000");
            BigDecimal max = new BigDecimal("1000");

            assertThatThrownBy(() -> productService.getProductsByPriceRange(min, max, pageable))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("minPrice");

            verify(productRepository, never()).findByPriceBetween(any(), any(), any());
        }
    }

    // -----------------------------------------------------------------------
    // Get All Categories
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getAllCategories()")
    class GetAllCategories {

        @Test
        @DisplayName("Returns sorted distinct categories")
        void returnsSortedCategories() {
            Product p1 = Product.builder().category("Electronics").name("A").price(BigDecimal.ONE).stock(1).active(true).build();
            Product p2 = Product.builder().category("Gaming").name("B").price(BigDecimal.ONE).stock(1).active(true).build();
            Product p3 = Product.builder().category("Accessories").name("C").price(BigDecimal.ONE).stock(1).active(true).build();
            Product p4 = Product.builder().category("Electronics").name("D").price(BigDecimal.ONE).stock(1).active(true).build();

            when(productRepository.findAll()).thenReturn(List.of(p1, p2, p3, p4));

            List<String> categories = productService.getAllCategories();

            assertThat(categories).containsExactly("Accessories", "Electronics", "Gaming");
            assertThat(categories).doesNotHaveDuplicates();
        }
    }
}
