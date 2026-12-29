package com.andr3yqq.cosmeticsshop.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    @EntityGraph(attributePaths = "brand")
    Product findBySku(String sku);

    @Override
    @EntityGraph(attributePaths = "brand")
    Optional<Product> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "brand")
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    // These two fill the collections of already loaded products with one query each. Joining both
    // in one query is not possible for List collections, and joining them to a page breaks its LIMIT.
    @Query("SELECT p FROM Product p LEFT JOIN FETCH p.images WHERE p IN :products")
    List<Product> fetchImages(@Param("products") Collection<Product> products);

    @Query("SELECT p FROM Product p LEFT JOIN FETCH p.features WHERE p IN :products")
    List<Product> fetchFeatures(@Param("products") Collection<Product> products);

    /**
     * @return 1 if the stock was reserved, 0 if there was not enough stock
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Product p
               SET p.availableStock = p.availableStock - :quantity,
                   p.status = CASE WHEN p.availableStock = :quantity THEN :outOfStock ELSE p.status END,
                   p.updatedAt = CURRENT_TIMESTAMP
             WHERE p.id = :id
               AND p.availableStock >= :quantity
            """)
    int decrementStock(@Param("id") Long id,
                       @Param("quantity") long quantity,
                       @Param("outOfStock") ProductStatus outOfStock);

    default boolean tryDecrementStock(Long id, long quantity) {
        return decrementStock(id, quantity, ProductStatus.OUT_OF_STOCK) == 1;
    }

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Product p
               SET p.availableStock = p.availableStock + :quantity,
                   p.status = CASE WHEN p.status = :outOfStock THEN :inStock ELSE p.status END,
                   p.updatedAt = CURRENT_TIMESTAMP
             WHERE p.id = :id
            """)
    void incrementStock(@Param("id") Long id,
                       @Param("quantity") long quantity,
                       @Param("outOfStock") ProductStatus outOfStock,
                       @Param("inStock") ProductStatus inStock);

    default void restoreStock(Long id, long quantity) {
        incrementStock(id, quantity, ProductStatus.OUT_OF_STOCK, ProductStatus.IN_STOCK);
    }
}
