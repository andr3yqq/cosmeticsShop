package com.andr3yqq.cosmeticsshop.order;

public record UpdateOrderRequest(
        String status,
        String paymentMethod
) {
}
