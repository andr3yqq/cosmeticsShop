package com.andr3yqq.cosmeticsshop.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        String orderNumber,
        String status,
        BigDecimal totalPrice,
        String paymentMethod,
        List<OrderItemResponse> orderItems,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
