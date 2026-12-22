package com.andr3yqq.cosmeticsshop.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;


public interface OrderService {
    Order createOrder(Long userId, CreateOrderRequest request);
    Order updateOrder(OrderDTO orderDTO);
    Order getOrderById(Long id);
    Page<Order> getOrdersByUserId(Long id, Pageable pageable);
    BigDecimal getFullOrderPrice(OrderDTO orderDTO);
    Page<Order> getAllOrders(Pageable pageable);

}
