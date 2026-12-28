package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.user.CurrentUserService;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = CartController.class,
    excludeAutoConfiguration = {
        SecurityAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
    }
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Import(CurrentUserService.class)
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartService cartService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CartMapper cartMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private User user;
    private Cart cart;
    private CartItem cartItem;
    private UpdateCartRequest updateCartRequest;
    private UpdateCartItemRequest updateItemRequest;
    private CartResponse cartResponse;
    private CartItemResponse cartItemResponse;

    @BeforeEach
    void setUp() {
        user = new User("test@example.com", "John", "Doe");
        user.setId(1L);
        user.setActive(true);

        cart = new Cart();
        cart.setId(10L);
        cart.setUser(user);
        cart.setCartItems(new ArrayList<>());

        cartItem = new CartItem();
        cartItem.setId(20L);
        cartItem.setCart(cart);
        cartItem.setQuantity(2);
        cartItem.setMomentPrice(new BigDecimal("10.0"));

        cart.getCartItems().add(cartItem);

        updateCartRequest = new UpdateCartRequest(10L, List.of(new AddCartItemRequest(5L, 2)));
        updateItemRequest = new UpdateCartItemRequest(20L, 2);

        cartItemResponse = new CartItemResponse(20L, 5L, 2);
        cartResponse = new CartResponse(10L, 1L, null, List.of(cartItemResponse));

        // Mock security context for test@example.com
        Authentication authentication = mock(Authentication.class);
        SecurityContext securityContext = mock(SecurityContext.class);
        Jwt jwtMock = mock(Jwt.class);

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn("test@example.com");
        when(authentication.getPrincipal()).thenReturn(jwtMock);
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_USER"))).when(authentication).getAuthorities();

        SecurityContextHolder.setContext(securityContext);

        // Stub user service retrieval
        when(userService.getOrCreateUserFromJwt(any())).thenReturn(user);
    }

    @Test
    void getMyCart_Success() throws Exception {
        when(cartService.createCart(1L)).thenReturn(cart);
        when(cartMapper.toCartResponse(any(Cart.class))).thenReturn(cartResponse);

        mockMvc.perform(get("/api/carts/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.userId").value(1L));
    }

    @Test
    void updateMyCart_Success() throws Exception {
        when(cartService.getCartById(10L)).thenReturn(cart);
        when(cartService.updateCart(any(UpdateCartRequest.class))).thenReturn(cart);
        when(cartMapper.toCartResponse(any(Cart.class))).thenReturn(cartResponse);

        mockMvc.perform(put("/api/carts/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateCartRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    @Test
    void updateMyCart_Forbidden_NotOwner() throws Exception {
        User anotherUser = new User();
        anotherUser.setId(99L);

        Cart foreignCart = new Cart();
        foreignCart.setId(10L);
        foreignCart.setUser(anotherUser);

        when(cartService.getCartById(10L)).thenReturn(foreignCart);

        mockMvc.perform(put("/api/carts/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateCartRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void clearMyCart_Success() throws Exception {
        when(cartService.getCartById(10L)).thenReturn(cart);
        when(cartService.clearCart(10L)).thenReturn(cart);
        when(cartMapper.toCartResponse(any(Cart.class))).thenReturn(cartResponse);

        mockMvc.perform(post("/api/carts/me/clear")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClearCartRequest(10L))))
                .andExpect(status().isOk());
    }

    @Test
    void updateCartItem_Success() throws Exception {
        when(cartService.getCartItemById(20L)).thenReturn(cartItem);
        when(cartService.updateCartItem(any(UpdateCartItemRequest.class))).thenReturn(cartItem);
        when(cartMapper.toCartItemResponse(any(CartItem.class))).thenReturn(cartItemResponse);

        mockMvc.perform(put("/api/carts/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateItemRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20L));
    }

    @Test
    void deleteCartItem_Success() throws Exception {
        when(cartService.getCartItemById(20L)).thenReturn(cartItem);
        when(cartService.deleteCartItemById(20L)).thenReturn(cartItem);
        when(cartMapper.toCartItemResponse(any(CartItem.class))).thenReturn(cartItemResponse);

        mockMvc.perform(delete("/api/carts/items/20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20L));
    }

    @Test
    void getFullCartPrice_Success() throws Exception {
        when(cartService.getFullCartPrice(any(CartPriceRequest.class))).thenReturn(new BigDecimal("20.0"));

        mockMvc.perform(post("/api/carts/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CartPriceRequest(updateCartRequest.cartItems()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(20.0));
    }

    @Test
    void updateMyCart_NegativeItemQuantity_ReturnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/carts/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":10,"cartItems":[{"productId":5,"quantity":-1}]}
                                """))
                .andExpect(status().isBadRequest());
    }
}
