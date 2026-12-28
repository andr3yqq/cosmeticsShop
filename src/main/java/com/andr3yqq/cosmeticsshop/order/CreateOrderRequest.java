package com.andr3yqq.cosmeticsshop.order;

import jakarta.validation.constraints.NotBlank;

public record CreateOrderRequest(
        @NotBlank(message = "Payment method is required")
        String paymentMethod
) {
}
