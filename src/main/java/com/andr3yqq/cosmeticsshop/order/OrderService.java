package com.andr3yqq.cosmeticsshop.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;



public interface OrderService {
    Order createOrder(Long userId, CreateOrderRequest request);
    Order updateOrder(Long id, UpdateOrderRequest request);
    Order getOrderById(Long id);
    Page<Order> getOrdersByUserId(Long id, Pageable pageable);
    Page<Order> getAllOrders(Pageable pageable);

}
