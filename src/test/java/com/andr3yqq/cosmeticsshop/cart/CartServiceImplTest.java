package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CartServiceImpl cartService;

    private User user;
    private Cart cart;
    private Product product;
    private CartItem cartItem;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");

        cart = new Cart();
        cart.setId(1L);
        cart.setUser(user);
        cart.setCartItems(new ArrayList<>());

        product = new Product();
        product.setId(10L);
        product.setPrice(new BigDecimal("99.99"));

        cartItem = new CartItem();
        cartItem.setId(20L);
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        cartItem.setMomentPrice(new BigDecimal("99.99"));

        cart.getCartItems().add(cartItem);
    }

    @Test
    void createCart_NewCart_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty(), Optional.of(cart));
        when(cartRepository.insertIfAbsent(1L)).thenReturn(1);

        Cart result = cartService.createCart(1L);

        assertSame(cart, result);
        assertEquals(user, result.getUser());
        verify(cartRepository, times(1)).insertIfAbsent(1L);
    }

    @Test
    void createCart_CreatedByParallelRequest_ReturnsThatCartUnchanged() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty(), Optional.of(cart));
        when(cartRepository.insertIfAbsent(1L)).thenReturn(0);

        Cart result = cartService.createCart(1L);

        assertSame(cart, result);
        assertEquals(List.of(cartItem), result.getCartItems());
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void createCart_ExistingCart_ReturnsExisting() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        Cart result = cartService.createCart(1L);

        assertNotNull(result);
        assertEquals(cart.getId(), result.getId());
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void createCart_UserNotFound_ThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> cartService.createCart(1L));
    }

    private void stubExistingCart() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(cartRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(cart));
    }

    @Test
    void addItem_NewProduct_AddsItemAtProductPrice() {
        Product other = new Product();
        other.setId(11L);
        other.setPrice(new BigDecimal("5.00"));
        when(productRepository.findById(11L)).thenReturn(Optional.of(other));
        stubExistingCart();

        Cart result = cartService.addItem(1L, new AddCartItemRequest(11L, 3));

        assertEquals(2, result.getCartItems().size());
        CartItem added = result.getCartItems().getLast();
        assertSame(cart, added.getCart());
        assertEquals(3, added.getQuantity());
        assertEquals(new BigDecimal("5.00"), added.getMomentPrice());
        assertEquals(new BigDecimal("214.98"), result.getTotalPrice());
    }

    @Test
    void addItem_ProductAlreadyInCart_IncreasesQuantity() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        stubExistingCart();

        Cart result = cartService.addItem(1L, new AddCartItemRequest(10L, 3));

        assertEquals(List.of(cartItem), result.getCartItems());
        assertEquals(5, cartItem.getQuantity());
    }

    @Test
    void addItem_QuantityOverflow_ThrowsException() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        stubExistingCart();

        assertThrows(IllegalArgumentException.class,
                () -> cartService.addItem(1L, new AddCartItemRequest(10L, Integer.MAX_VALUE)));
        assertEquals(2, cartItem.getQuantity());
    }

    @Test
    void addItem_UnknownProduct_ThrowsException() {
        when(productRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> cartService.addItem(1L, new AddCartItemRequest(10L, 1)));
    }

    @Test
    void updateItem_SetsQuantityAndCurrentPrice() {
        cartItem.setMomentPrice(new BigDecimal("1.00"));
        when(cartRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(cart));

        Cart result = cartService.updateItem(1L, 20L, new UpdateCartItemRequest(1));

        assertSame(cart, result);
        assertEquals(1, cartItem.getQuantity());
        assertEquals(new BigDecimal("99.99"), cartItem.getMomentPrice());
    }

    @Test
    void updateItem_NotInOwnCart_ThrowsNotFound() {
        when(cartRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(cart));

        assertThrows(NotFoundException.class, () -> cartService.updateItem(1L, 99L, new UpdateCartItemRequest(1)));
    }

    @Test
    void removeItem_Success() {
        when(cartRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(cart));

        Cart result = cartService.removeItem(1L, 20L);

        assertTrue(result.getCartItems().isEmpty());
        assertEquals(BigDecimal.ZERO, result.getTotalPrice());
    }

    @Test
    void removeItem_NoCart_ThrowsNotFound() {
        when(cartRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> cartService.removeItem(1L, 20L));
    }

    @Test
    void clearCart_RemovesAllItems() {
        when(cartRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(cart));

        cartService.clearCart(1L);

        assertTrue(cart.getCartItems().isEmpty());
    }

    @Test
    void clearCart_NoCart_IsNoOp() {
        when(cartRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> cartService.clearCart(1L));
    }
}
