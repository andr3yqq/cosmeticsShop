package com.andr3yqq.cosmeticsshop.image;

public record ImageResponse(
        Long id,
        String imageUrl,
        String name,
        String type
) {
}
