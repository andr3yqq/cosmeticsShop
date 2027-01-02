package com.andr3yqq.cosmeticsshop.review;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long productId,
        Long authorId,
        Integer rating,
        String comment,
        Instant createdAt
) {
}
