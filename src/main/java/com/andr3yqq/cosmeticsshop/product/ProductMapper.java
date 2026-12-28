package com.andr3yqq.cosmeticsshop.product;

import com.andr3yqq.cosmeticsshop.image.ImageMapper;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = ImageMapper.class)
public interface ProductMapper {
    ProductResponse toProductResponse(Product product);
}
