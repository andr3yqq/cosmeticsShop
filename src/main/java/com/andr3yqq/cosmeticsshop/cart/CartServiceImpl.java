package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Cart createCart(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null when creating a cart.");
        }
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));

        Optional<Cart> existingCart = cartRepository.findByUserId(userId);
        if (existingCart.isPresent()) {
            return existingCart.get();
        }

        cartRepository.insertIfAbsent(userId);
        return cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Cart not found for user id: " + userId));
    }

    @Override
    @Transactional
    public Cart updateCart(UpdateCartRequest request) {
        if (request == null || request.id() == null) {
            throw new IllegalArgumentException("Cart ID must not be null when updating a cart.");
        }

        Cart cart = cartRepository.findById(request.id())
                .orElseThrow(() -> new NotFoundException("Cart not found with id: " + request.id()));

        cart.setUpdatedAt(LocalDateTime.now());

        if (cart.getCartItems() == null) {
            cart.setCartItems(new ArrayList<>());
        } else {
            cart.getCartItems().clear();
        }

        if (request.cartItems() != null) {
            for (AddCartItemRequest itemRequest : request.cartItems()) {
                Product product = productRepository.findById(itemRequest.productId())
                        .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + itemRequest.productId()));
                CartItem item = new CartItem();
                item.setCart(cart);
                item.setProduct(product);
                item.setQuantity(itemRequest.quantity());
                item.setMomentPrice(product.getPrice());
                cart.getCartItems().add(item);
            }
        }

        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public Cart clearCart(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Cart ID must not be null when clearing a cart.");
        }

        Cart cart = cartRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cart not found with id: " + id));

        if (cart.getCartItems() != null) {
            cart.getCartItems().clear();
        }
        cart.setUpdatedAt(LocalDateTime.now());

        return cartRepository.save(cart);
    }

    @Override
    public Cart getCartById(Long id) {
        return cartRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cart not found with id: " + id));
    }

    @Override
    public CartItem getCartItemById(Long id) {
        return cartItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cart item not found with id: " + id));
    }

    @Override
    @Transactional
    public CartItem updateCartItem(UpdateCartItemRequest request) {
        if (request == null || request.id() == null) {
            throw new IllegalArgumentException("Cart item ID must not be null when updating a cart item.");
        }

        CartItem cartItem = cartItemRepository.findById(request.id())
                .orElseThrow(() -> new NotFoundException("Cart item not found with id: " + request.id()));

        cartItem.setQuantity(request.quantity());
        if (cartItem.getProduct() != null) {
            cartItem.setMomentPrice(cartItem.getProduct().getPrice());
        }

        if (cartItem.getCart() != null) {
            cartItem.getCart().setUpdatedAt(LocalDateTime.now());
            cartRepository.save(cartItem.getCart());
        }

        return cartItemRepository.save(cartItem);
    }

    @Override
    @Transactional
    public CartItem deleteCartItemById(Long id) {
        CartItem cartItem = cartItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cart item not found with id: " + id));

        Cart cart = cartItem.getCart();
        if (cart != null && cart.getCartItems() != null) {
            cart.getCartItems().remove(cartItem);
            cart.setUpdatedAt(LocalDateTime.now());
            cartRepository.save(cart);
        }

        cartItemRepository.delete(cartItem);
        return cartItem;
    }

    @Override
    public BigDecimal getFullCartPrice(CartPriceRequest request) {
        if (request == null || request.cartItems() == null) {
            return BigDecimal.ZERO;
        }

        return request.cartItems().stream()
                .map(item -> {
                    Product product = productRepository.findById(item.productId())
                            .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + item.productId()));
                    return product.getPrice().multiply(BigDecimal.valueOf(item.quantity()));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
