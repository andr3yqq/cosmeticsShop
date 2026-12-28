package com.andr3yqq.cosmeticsshop.cart;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateCartRequest(
        @NotNull(message = "Cart ID cannot be null")
        Long id,
        List<@Valid @NotNull AddCartItemRequest> cartItems
) {
}
