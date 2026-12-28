package com.andr3yqq.cosmeticsshop.order;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long orderId,
        Long productId,
        Integer quantity,
        BigDecimal pricePerItem
) {
}
