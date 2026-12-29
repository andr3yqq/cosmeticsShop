package com.andr3yqq.cosmeticsshop.cart;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByUserId(Long userId);

    @Query("SELECT c FROM Cart c LEFT JOIN FETCH c.cartItems i LEFT JOIN FETCH i.product WHERE c = :cart")
    Optional<Cart> fetchItems(@Param("cart") Cart cart);

    /**
     * Locks the cart row so parallel changes to the same cart run one after another.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cart c WHERE c.user.id = :userId")
    Optional<Cart> findByUserIdForUpdate(@Param("userId") Long userId);

    /**
     * @return 1 if an empty cart was created, 0 if the user already has one
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO carts (user_id, created_at, updated_at)
            VALUES (:userId, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("userId") Long userId);
}

