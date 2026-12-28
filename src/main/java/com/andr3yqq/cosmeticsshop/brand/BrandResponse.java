package com.andr3yqq.cosmeticsshop.brand;

public record BrandResponse(
        Long id,
        String name,
        String description,
        Long imageId
) {
}
