package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.user.CurrentUserService;
import com.andr3yqq.cosmeticsshop.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/carts")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final CurrentUserService currentUserService;
    private final CartMapper cartMapper;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartResponse> getMyCart() {
        User user = currentUserService.get();

        // Get or create the cart for this user
        Cart cart = cartService.createCart(user.getId());
        return ResponseEntity.ok(cartMapper.toCartResponse(cart));
    }

    @PutMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartResponse> updateMyCart(@Valid @RequestBody UpdateCartRequest request) {
        Cart existingCart = cartService.getCartById(request.id());

        // Enforce ownership: Cart must belong to the authenticated user
        currentUserService.requireOwnerOrAdmin(existingCart.getUser());
        Cart updatedCart = cartService.updateCart(request);
        return ResponseEntity.ok(cartMapper.toCartResponse(updatedCart));
    }

    @PostMapping("/me/clear")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartResponse> clearMyCart(@Valid @RequestBody ClearCartRequest request) {
        Cart existingCart = cartService.getCartById(request.id());

        currentUserService.requireOwnerOrAdmin(existingCart.getUser());
        Cart clearedCart = cartService.clearCart(request.id());
        return ResponseEntity.ok(cartMapper.toCartResponse(clearedCart));
    }

    @PutMapping("/items")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartItemResponse> updateCartItem(@Valid @RequestBody UpdateCartItemRequest request) {
        CartItem existingItem = cartService.getCartItemById(request.id());

        currentUserService.requireOwnerOrAdmin(existingItem.getCart().getUser());

        CartItem updatedItem = cartService.updateCartItem(request);
        return ResponseEntity.ok(cartMapper.toCartItemResponse(updatedItem));
    }

    @DeleteMapping("/items/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartItemResponse> deleteCartItem(@PathVariable Long id) {
        CartItem existingItem = cartService.getCartItemById(id);

        currentUserService.requireOwnerOrAdmin(existingItem.getCart().getUser());

        CartItem deletedItem = cartService.deleteCartItemById(id);
        return ResponseEntity.ok(cartMapper.toCartItemResponse(deletedItem));
    }

    @PostMapping("/price")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<BigDecimal> getFullCartPrice(@Valid @RequestBody CartPriceRequest request) {
        BigDecimal price = cartService.getFullCartPrice(request);
        return ResponseEntity.ok(price);
    }
}
