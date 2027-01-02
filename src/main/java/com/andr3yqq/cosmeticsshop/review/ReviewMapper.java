package com.andr3yqq.cosmeticsshop.review;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReviewMapper {
    @Mapping(source = "product.id", target = "productId")
    @Mapping(source = "author.id", target = "authorId")
    ReviewResponse toReviewResponse(Review review);
}
