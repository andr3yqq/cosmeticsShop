package com.andr3yqq.cosmeticsshop.cart;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CartResponse(
        Long id,
        Long userId,
        LocalDateTime updatedAt,
        List<CartItemResponse> cartItems,
        BigDecimal totalPrice
) {
}
