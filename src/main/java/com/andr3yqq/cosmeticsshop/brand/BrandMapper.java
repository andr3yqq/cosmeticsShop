package com.andr3yqq.cosmeticsshop.brand;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BrandMapper {
    @Mapping(source = "logo.id", target = "imageId")
    BrandResponse toBrandResponse(Brand brand);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "logo", ignore = true)
    Brand toBrand(BrandRequest request);

    List<BrandResponse> toBrandResponseList(List<Brand> brands);
}
