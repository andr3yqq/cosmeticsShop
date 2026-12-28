package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.image.ImageResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
        Long id,
        String sku,
        String brand,
        String name,
        String description,
        BigDecimal price,
        BigDecimal lastPrice,
        Long availableStock,
        String category,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<ImageResponse> images,
        List<String> features
) {
}
