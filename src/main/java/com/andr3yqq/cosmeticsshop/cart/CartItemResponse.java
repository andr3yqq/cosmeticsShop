package com.andr3yqq.cosmeticsshop.cart;

public record CartItemResponse(
        Long id,
        Long productId,
        Integer quantity
) {
}
