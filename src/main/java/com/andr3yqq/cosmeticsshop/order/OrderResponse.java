package com.andr3yqq.cosmeticsshop.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        String orderNumber,
        String status,
        BigDecimal totalPrice,
        String paymentMethod,
        ShippingAddress shippingAddress,
        List<OrderItemResponse> orderItems,
        Instant createdAt,
        Instant updatedAt
) {
}
