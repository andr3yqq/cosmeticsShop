package com.andr3yqq.cosmeticsshop.cart;

public interface CartService {
    Cart createCart(Long userId);
    Cart addItem(Long userId, AddCartItemRequest request);
    Cart updateItem(Long userId, Long itemId, UpdateCartItemRequest request);
    Cart removeItem(Long userId, Long itemId);
    void clearCart(Long userId);
}
