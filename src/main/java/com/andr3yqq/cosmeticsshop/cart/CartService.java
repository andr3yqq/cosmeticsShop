package com.andr3yqq.cosmeticsshop.cart;

import java.math.BigDecimal;

public interface CartService {
    Cart createCart(Long userId);
    Cart updateCart(UpdateCartRequest request);
    Cart clearCart(Long id);
    Cart getCartById(Long id);
    CartItem getCartItemById(Long id);
    CartItem updateCartItem(UpdateCartItemRequest request);
    CartItem deleteCartItemById(Long id);
    BigDecimal getFullCartPrice(CartPriceRequest request);
}
