package com.andr3yqq.cosmeticsshop.cart;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CartResponse(
        Long id,
        Long userId,
        Instant updatedAt,
        List<CartItemResponse> cartItems,
        BigDecimal totalPrice
) {
}
