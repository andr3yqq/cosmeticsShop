package com.andr3yqq.cosmeticsshop.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Page<Order> findByUserId(Long userId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "orderItems")
    Optional<Order> findById(Long id);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.orderItems WHERE o IN :orders")
    List<Order> fetchItems(@Param("orders") Collection<Order> orders);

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
