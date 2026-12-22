package com.andr3yqq.cosmeticsshop.cart;

import java.math.BigDecimal;

public interface CartService {
    Cart createCart(CartDTO cartDTO);
    Cart updateCart(CartDTO cartDTO);
    Cart clearCart(CartDTO cartDTO);
    Cart getCartById(Long id);
    CartItem getCartItemById(Long id);
    CartItem updateCartItem(CartItemDTO cartItemDTO);
    CartItem deleteCartItemById(Long id);
    BigDecimal getFullCartPrice(CartDTO cartDTO);
}
