package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.user.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/carts/me")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final CurrentUserService currentUserService;
    private final CartMapper cartMapper;

    @GetMapping
    public ResponseEntity<CartResponse> getMyCart() {
        // Get or create the cart for this user
        Cart cart = cartService.createCart(currentUserService.get().getId());
        return ResponseEntity.ok(cartMapper.toCartResponse(cart));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearMyCart() {
        cartService.clearCart(currentUserService.get().getId());
        return ResponseEntity.noContent().build();
    }

    // The item endpoints return the whole cart so the client gets the new total.

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        Cart cart = cartService.addItem(currentUserService.get().getId(), request);
        return ResponseEntity.ok(cartMapper.toCartResponse(cart));
    }

    @PatchMapping("/items/{id}")
    public ResponseEntity<CartResponse> updateItem(@PathVariable Long id, @Valid @RequestBody UpdateCartItemRequest request) {
        Cart cart = cartService.updateItem(currentUserService.get().getId(), id, request);
        return ResponseEntity.ok(cartMapper.toCartResponse(cart));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<CartResponse> removeItem(@PathVariable Long id) {
        Cart cart = cartService.removeItem(currentUserService.get().getId(), id);
        return ResponseEntity.ok(cartMapper.toCartResponse(cart));
    }
}
