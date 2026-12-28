package com.andr3yqq.cosmeticsshop.cart;

import jakarta.validation.constraints.NotNull;

public record ClearCartRequest(
        @NotNull(message = "Cart ID cannot be null")
        Long id
) {
}
