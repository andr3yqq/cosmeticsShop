package com.andr3yqq.cosmeticsshop.cart;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CartPriceRequest(
        List<@Valid @NotNull AddCartItemRequest> cartItems
) {
}
