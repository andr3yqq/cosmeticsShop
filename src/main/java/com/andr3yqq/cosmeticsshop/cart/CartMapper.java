package com.andr3yqq.cosmeticsshop.cart;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CartMapper {
    @Mapping(source = "user.id", target = "userId")
    CartResponse toCartResponse(Cart cart);

    @Mapping(source = "product.id", target = "productId")
    CartItemResponse toCartItemResponse(CartItem cartItem);
}
