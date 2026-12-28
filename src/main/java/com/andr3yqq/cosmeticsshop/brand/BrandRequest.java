package com.andr3yqq.cosmeticsshop.brand;

import jakarta.validation.constraints.NotBlank;

public record BrandRequest(
        @NotBlank(message = "Brand name cannot be blank")
        String name,
        String description,
        Long imageId
) {
}
