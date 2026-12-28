package com.andr3yqq.cosmeticsshop.image;

import jakarta.validation.constraints.NotBlank;

public record ImageRequest(
        @NotBlank(message = "Image URL cannot be blank")
        String imageUrl,
        String name,
        @NotBlank(message = "Type cannot be blank")
        String type
) {
}
