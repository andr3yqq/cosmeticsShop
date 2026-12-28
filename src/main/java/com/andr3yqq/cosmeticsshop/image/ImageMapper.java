package com.andr3yqq.cosmeticsshop.image;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ImageMapper {
    ImageResponse toImageResponse(Image image);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    Image toImage(ImageRequest request);
}
