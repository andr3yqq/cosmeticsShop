package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.image.ImageRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;

public record UpdateProductRequest(
        @NotNull(message = "Product ID cannot be null")
        Long id,
        @NotBlank(message = "SKU cannot be blank")
        String sku,
        @NotBlank(message = "Brand cannot be blank")
        String brand,
        @NotBlank(message = "Name cannot be blank")
        String name,
        String description,
        @PositiveOrZero(message = "Price must be greater than or equal to zero")
        @Digits(integer = 10, fraction = 2, message = "Price must have at most 10 integer digits and 2 decimal places")
        BigDecimal price,
        @PositiveOrZero(message = "Stock must be greater than or equal to zero")
        Long availableStock,
        @NotNull(message = "Category cannot be null")
        String category,
        @NotNull(message = "Status cannot be null")
        String status,
        List<@Valid @NotNull ImageRequest> images,
        List<String> features
) {
}
