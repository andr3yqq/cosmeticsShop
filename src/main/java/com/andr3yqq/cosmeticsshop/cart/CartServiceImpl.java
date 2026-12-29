package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Cart createCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cartRepository.fetchItems(cart);
        return cart;
    }

    private Cart getOrCreateCart(Long userId) {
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
    public Cart addItem(Long userId, AddCartItemRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + request.productId()));

        getOrCreateCart(userId);
        Cart cart = cartRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Cart not found for user id: " + userId));
        cartRepository.fetchItems(cart);

        CartItem item = cart.getCartItems().stream()
                .filter(existing -> existing.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElse(null);
        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(request.quantity());
            cart.getCartItems().add(item);
        } else {
            item.setQuantity(addQuantities(item.getQuantity(), request.quantity()));
        }
        item.setMomentPrice(product.getPrice());
        cart.setUpdatedAt(Instant.now());

        return cart;
    }

    @Override
    @Transactional
    public Cart updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        CartItem item = findItemForUpdate(userId, itemId);
        item.setQuantity(request.quantity());
        item.setMomentPrice(item.getProduct().getPrice());

        Cart cart = item.getCart();
        cart.setUpdatedAt(Instant.now());
        return cart;
    }

    @Override
    @Transactional
    public Cart removeItem(Long userId, Long itemId) {
        CartItem item = findItemForUpdate(userId, itemId);

        Cart cart = item.getCart();
        cart.getCartItems().remove(item);
        cart.setUpdatedAt(Instant.now());
        return cart;
    }

    @Override
    @Transactional
    public void clearCart(Long userId) {
        cartRepository.findByUserIdForUpdate(userId).ifPresent(cart -> {
            cart.getCartItems().clear();
            cart.setUpdatedAt(Instant.now());
        });
    }

    // Looks only inside the user's own cart, so another user's item is simply not found.
    private CartItem findItemForUpdate(Long userId, Long itemId) {
        Optional<Cart> lockedCart = cartRepository.findByUserIdForUpdate(userId);
        lockedCart.ifPresent(cartRepository::fetchItems);
        return lockedCart.stream()
                .flatMap(cart -> cart.getCartItems().stream())
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Cart item not found with id: " + itemId));
    }

    private static int addQuantities(int current, int added) {
        try {
            return Math.addExact(current, added);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Quantity is too large.");
        }
    }
}
