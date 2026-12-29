package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.image.ImageMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = ImageMapper.class)
public interface ProductMapper {
    @Mapping(source = "brand.name", target = "brand")
    ProductResponse toProductResponse(Product product);
}
