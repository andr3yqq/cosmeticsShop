package com.andr3yqq.cosmeticsshop.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Product findBySku(String sku);

    Page<Product> findAllByBrand(String brand, Pageable pageable);

    Page<Product> findAllByCategory(ProductCategory category, Pageable pageable);

    Page<Product> findAllByName(String name, Pageable pageable);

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
