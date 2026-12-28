package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.user.CurrentUserService;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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
    controllers = OrderController.class,
    excludeAutoConfiguration = {
        SecurityAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
    }
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Import(CurrentUserService.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private OrderMapper orderMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private User user;
    private User adminUser;
    private Order order;
    private OrderResponse orderResponse;

    @BeforeEach
    void setUp() {
        user = new User("test@example.com", "John", "Doe");
        user.setId(1L);
        user.setActive(true);

        adminUser = new User("admin@example.com", "Admin", "User");
        adminUser.setId(2L);
        adminUser.setActive(true);

        order = new Order();
        order.setId(10L);
        order.setUser(user);
        order.setOrderNumber("ORD-12345");
        order.setStatus(OrderStatus.PENDING);
        order.setTotalPrice(new BigDecimal("40.0"));
        order.setPaymentMethod("CREDIT_CARD");
        order.setOrderItems(new ArrayList<>());

        orderResponse = responseWithStatus("PENDING");

        // Default mock authentication for test@example.com
        mockSecurityContext(user);
    }

    private void mockSecurityContext(User activeUser) {
        Authentication authentication = mock(Authentication.class);
        SecurityContext securityContext = mock(SecurityContext.class);
        Jwt jwtMock = mock(Jwt.class);

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(activeUser.getEmail());
        when(authentication.getPrincipal()).thenReturn(jwtMock);
        
        String roleName = activeUser == adminUser ? "ROLE_ADMIN" : "ROLE_USER";
        doReturn(List.of(new SimpleGrantedAuthority(roleName))).when(authentication).getAuthorities();

        SecurityContextHolder.setContext(securityContext);

        when(userService.getOrCreateUserFromJwt(any())).thenReturn(activeUser);
    }

    @Test
    void createOrder_Success() throws Exception {
        when(orderService.createOrder(eq(1L), any(CreateOrderRequest.class))).thenReturn(order);
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(orderResponse);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateOrderRequest("CREDIT_CARD"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.orderNumber").value("ORD-12345"))
                .andExpect(jsonPath("$.paymentMethod").value("CREDIT_CARD"));
    }

    @Test
    void createOrder_ClientSuppliedStatusAndOrderNumber_AreNotPassedToService() throws Exception {
        when(orderService.createOrder(eq(1L), any(CreateOrderRequest.class))).thenReturn(order);
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(orderResponse);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"paymentMethod":"CREDIT_CARD","status":"DELIVERED","orderNumber":"ORD-HACKED","userId":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Only the authenticated user's id and the payment method reach the service
        verify(orderService).createOrder(1L, new CreateOrderRequest("CREDIT_CARD"));
    }

    @Test
    void createOrder_MissingPaymentMethod_BadRequest() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(orderService, never()).createOrder(any(), any());
    }

    @Test
    void createOrder_BadRequest() throws Exception {
        when(orderService.createOrder(eq(1L), any(CreateOrderRequest.class))).thenThrow(new IllegalArgumentException("Cart is empty"));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateOrderRequest("CREDIT_CARD"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMyOrders_Success() throws Exception {
        when(orderService.getOrdersByUserId(eq(1L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(order)));
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(orderResponse);

        mockMvc.perform(get("/api/orders/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10L));
    }

    @Test
    void getOrderById_Success_Owner() throws Exception {
        when(orderService.getOrderById(10L)).thenReturn(order);
        when(orderMapper.toOrderResponse(order)).thenReturn(orderResponse);

        mockMvc.perform(get("/api/orders/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    @Test
    void getOrderById_Forbidden_NotOwner() throws Exception {
        User anotherUser = new User();
        anotherUser.setId(99L);
        order.setUser(anotherUser);

        when(orderService.getOrderById(10L)).thenReturn(order);

        mockMvc.perform(get("/api/orders/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getOrderById_Success_Admin() throws Exception {
        // Change security context to admin, order belongs to normal user
        mockSecurityContext(adminUser);

        when(orderService.getOrderById(10L)).thenReturn(order);
        when(orderMapper.toOrderResponse(order)).thenReturn(orderResponse);

        mockMvc.perform(get("/api/orders/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    @Test
    void getAllOrders_Success_Admin() throws Exception {
        mockSecurityContext(adminUser);

        when(orderService.getAllOrders(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(order)));
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(orderResponse);

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10L));
    }

    @Test
    void getAllOrders_Forbidden_NotAdmin() throws Exception {
        // Standard user context
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateOrder_Success_Admin() throws Exception {
        mockSecurityContext(adminUser);

        UpdateOrderRequest updateRequest = new UpdateOrderRequest("SHIPPED", null);

        when(orderService.getOrderById(10L)).thenReturn(order);
        when(orderService.updateOrder(eq(10L), any(UpdateOrderRequest.class))).thenReturn(order);
        
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(responseWithStatus("SHIPPED"));

        mockMvc.perform(put("/api/orders/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPED"));
    }

    @Test
    void updateOrder_Success_UserCancelPending() throws Exception {
        UpdateOrderRequest updateRequest = new UpdateOrderRequest("CANCELLED", null);

        when(orderService.getOrderById(10L)).thenReturn(order); // Order status is PENDING
        when(orderService.updateOrder(eq(10L), any(UpdateOrderRequest.class))).thenReturn(order);
        
        when(orderMapper.toOrderResponse(any(Order.class))).thenReturn(responseWithStatus("CANCELLED"));

        mockMvc.perform(put("/api/orders/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void updateOrder_Forbidden_UserCannotSetPaid() throws Exception {
        UpdateOrderRequest updateRequest = new UpdateOrderRequest("PAID", null); // Standard user cannot pay/ship orders directly

        when(orderService.getOrderById(10L)).thenReturn(order);

        mockMvc.perform(put("/api/orders/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateOrder_Conflict_InvalidStatusTransition() throws Exception {
        mockSecurityContext(adminUser);

        UpdateOrderRequest updateRequest = new UpdateOrderRequest("PAID", null);

        when(orderService.getOrderById(10L)).thenReturn(order);
        when(orderService.updateOrder(eq(10L), any(UpdateOrderRequest.class)))
                .thenThrow(new InvalidOrderStatusTransitionException(OrderStatus.CANCELLED, OrderStatus.PAID));

        mockMvc.perform(put("/api/orders/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isConflict());
    }

    private static OrderResponse responseWithStatus(String status) {
        return new OrderResponse(10L, 1L, "ORD-12345", status, new BigDecimal("40.0"), "CREDIT_CARD",
                List.of(), null, null);
    }
}
