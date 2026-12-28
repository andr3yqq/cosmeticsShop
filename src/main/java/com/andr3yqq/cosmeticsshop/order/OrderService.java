package com.andr3yqq.cosmeticsshop.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;



public interface OrderService {
    Order createOrder(Long userId, CreateOrderRequest request);
    Order cancelOrder(Long id);
    Order updateOrderStatus(Long id, UpdateOrderStatusRequest request);
    Order getOrderById(Long id);
    Page<Order> getOrdersByUserId(Long id, Pageable pageable);
    Page<Order> getAllOrders(Pageable pageable);

}
