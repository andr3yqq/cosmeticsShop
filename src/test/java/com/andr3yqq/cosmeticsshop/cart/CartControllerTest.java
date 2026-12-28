package com.andr3yqq.cosmeticsshop.cart;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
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
    private CartResponse cartResponse;

    @BeforeEach
    void setUp() {
        user = new User("test@example.com", "John", "Doe");
        user.setId(1L);
        user.setActive(true);

        cart = new Cart();
        cart.setId(10L);
        cart.setUser(user);
        cart.setCartItems(new ArrayList<>());

        cartResponse = new CartResponse(10L, 1L, null, List.of(new CartItemResponse(20L, 5L, 2)), new BigDecimal("20.0"));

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
                .andExpect(jsonPath("$.userId").value(1L))
                .andExpect(jsonPath("$.totalPrice").value(20.0));
    }

    @Test
    void clearMyCart_Success() throws Exception {
        mockMvc.perform(delete("/api/carts/me"))
                .andExpect(status().isNoContent());

        verify(cartService).clearCart(1L);
    }

    @Test
    void addItem_Success() throws Exception {
        AddCartItemRequest request = new AddCartItemRequest(5L, 2);
        when(cartService.addItem(1L, request)).thenReturn(cart);
        when(cartMapper.toCartResponse(cart)).thenReturn(cartResponse);

        mockMvc.perform(post("/api/carts/me/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartItems[0].productId").value(5L))
                .andExpect(jsonPath("$.totalPrice").value(20.0));
    }

    @Test
    void addItem_NegativeQuantity_ReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/carts/me/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId":5,"quantity":-1}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void updateItem_Success() throws Exception {
        UpdateCartItemRequest request = new UpdateCartItemRequest(3);
        when(cartService.updateItem(1L, 20L, request)).thenReturn(cart);
        when(cartMapper.toCartResponse(cart)).thenReturn(cartResponse);

        mockMvc.perform(patch("/api/carts/me/items/20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    @Test
    void updateItem_ZeroQuantity_ReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/api/carts/me/items/20")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void removeItem_Success() throws Exception {
        when(cartService.removeItem(1L, 20L)).thenReturn(cart);
        when(cartMapper.toCartResponse(cart)).thenReturn(cartResponse);

        mockMvc.perform(delete("/api/carts/me/items/20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    @Test
    void removeItem_NotInOwnCart_ReturnsNotFound() throws Exception {
        when(cartService.removeItem(1L, 99L)).thenThrow(new NotFoundException("Cart item not found with id: 99"));

        mockMvc.perform(delete("/api/carts/me/items/99"))
                .andExpect(status().isNotFound());
    }
}
