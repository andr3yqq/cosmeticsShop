package com.andr3yqq.cosmeticsshop.cart;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByUserId(Long userId);

    /**
     * @return 1 if an empty cart was created, 0 if the user already has one
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO carts (user_id, updated_at)
            VALUES (:userId, CURRENT_TIMESTAMP)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("userId") Long userId);
}

