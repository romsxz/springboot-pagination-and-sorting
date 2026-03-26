package com.example.pagination.repository;

import com.example.pagination.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Find all products by category with pagination and sorting.
     */
    Page<Product> findByCategory(String category, Pageable pageable);

    /**
     * Find all active/inactive products with pagination and sorting.
     */
    Page<Product> findByActive(Boolean active, Pageable pageable);

    /**
     * Find products by category and active status.
     */
    Page<Product> findByCategoryAndActive(String category, Boolean active, Pageable pageable);

    /**
     * Full-text search across name and description with optional category filter,
     * price range, and active status — all combined with dynamic pagination.
     *
     * Using JPQL with named parameters keeps the query database-agnostic.
     * The :#{#category} trick lets us pass null to skip category filtering.
     */
    @Query("""
            SELECT p FROM Product p
            WHERE (:keyword IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                                    OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:category IS NULL OR p.category = :category)
              AND (:active IS NULL OR p.active = :active)
              AND (:minPrice IS NULL OR p.price >= :minPrice)
              AND (:maxPrice IS NULL OR p.price <= :maxPrice)
            """)
    Page<Product> search(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("active") Boolean active,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable
    );

    /**
     * Find products within a price range with pagination and sorting.
     */
    Page<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    /**
     * Case-insensitive name contains search with pagination.
     */
    Page<Product> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
