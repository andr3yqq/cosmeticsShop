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
    public ResponseEntity<CartDTO> getMyCart() {
        User user = currentUserService.get();

        // Get or create the cart for this user
        CartDTO initialDTO = new CartDTO();
        initialDTO.setUserId(user.getId());
        Cart cart = cartService.createCart(initialDTO);
        return ResponseEntity.ok(cartMapper.toCartDTO(cart));
    }

    @PutMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartDTO> updateMyCart(@Valid @RequestBody CartDTO cartDTO) {
        Cart existingCart = cartService.getCartById(cartDTO.getId());

        // Enforce ownership: Cart must belong to the authenticated user
        User user = currentUserService.requireOwnerOrAdmin(existingCart.getUser());

        cartDTO.setUserId(user.getId()); // ensure they don't overwrite user ID to someone else
        Cart updatedCart = cartService.updateCart(cartDTO);
        return ResponseEntity.ok(cartMapper.toCartDTO(updatedCart));
    }

    @PostMapping("/me/clear")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartDTO> clearMyCart(@RequestBody CartDTO cartDTO) {
        Cart existingCart = cartService.getCartById(cartDTO.getId());

        User user = currentUserService.requireOwnerOrAdmin(existingCart.getUser());

        cartDTO.setUserId(user.getId());
        Cart clearedCart = cartService.clearCart(cartDTO);
        return ResponseEntity.ok(cartMapper.toCartDTO(clearedCart));
    }

    @PutMapping("/items")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartItemDTO> updateCartItem(@Valid @RequestBody CartItemDTO cartItemDTO) {
        CartItem existingItem = cartService.getCartItemById(cartItemDTO.getId());

        currentUserService.requireOwnerOrAdmin(existingItem.getCart().getUser());

        CartItem updatedItem = cartService.updateCartItem(cartItemDTO);
        return ResponseEntity.ok(cartMapper.toCartItemDTO(updatedItem));
    }

    @DeleteMapping("/items/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CartItemDTO> deleteCartItem(@PathVariable Long id) {
        CartItem existingItem = cartService.getCartItemById(id);

        currentUserService.requireOwnerOrAdmin(existingItem.getCart().getUser());

        CartItem deletedItem = cartService.deleteCartItemById(id);
        return ResponseEntity.ok(cartMapper.toCartItemDTO(deletedItem));
    }

    @PostMapping("/price")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<BigDecimal> getFullCartPrice(@RequestBody CartDTO cartDTO) {
        if (cartDTO.getId() != null) {
            Cart existingCart = cartService.getCartById(cartDTO.getId());
            currentUserService.requireOwnerOrAdmin(existingCart.getUser());
        }

        BigDecimal price = cartService.getFullCartPrice(cartDTO);
        return ResponseEntity.ok(price);
    }
}
