package com.andr3yqq.cosmeticsshop.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Page<Order> findByUserId(Long userId, Pageable pageable);

    /**
     * @return 1 if the status was changed, 0 if the order no longer has the expected status
     */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Order o SET o.status = :target WHERE o.id = :id AND o.status = :expected")
    int updateStatusIfCurrent(@Param("id") Long id,
                              @Param("expected") OrderStatus expected,
                              @Param("target") OrderStatus target);

    default boolean tryChangeStatus(Long id, OrderStatus expected, OrderStatus target) {
        return updateStatusIfCurrent(id, expected, target) == 1;
    }
}
