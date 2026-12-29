package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.address.Address;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.cart.Cart;
import com.andr3yqq.cosmeticsshop.cart.CartItem;
import com.andr3yqq.cosmeticsshop.cart.CartRepository;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.product.ProductStatus;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    private User user;
    private Cart cart;
    private Product product;
    private CartItem cartItem;
    private CreateOrderRequest createRequest;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");
        user.setAddress(new Address(3L, "123 Street", "Apt 1", "City", "State", "12345", "Country"));

        product = new Product();
        product.setId(10L);
        product.setName("Moisturizer");
        product.setPrice(new BigDecimal("20.0"));
        product.setAvailableStock(10L);
        product.setStatus(ProductStatus.IN_STOCK);

        cart = new Cart();
        cart.setId(100L);
        cart.setUser(user);
        cart.setCartItems(new ArrayList<>());

        cartItem = new CartItem();
        cartItem.setId(200L);
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        cartItem.setMomentPrice(new BigDecimal("20.0"));

        cart.getCartItems().add(cartItem);

        createRequest = new CreateOrderRequest("CREDIT_CARD");
    }

    @Test
    void createOrder_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.tryDecrementStock(10L, 2L)).thenReturn(true);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(5L);
            return o;
        });
        when(cartRepository.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder(1L, createRequest);

        assertNotNull(result);
        assertEquals(5L, result.getId());
        assertEquals(user, result.getUser());
        assertEquals("CREDIT_CARD", result.getPaymentMethod());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        assertEquals(new ShippingAddress("123 Street", "Apt 1", "City", "State", "12345", "Country"),
                result.getShippingAddress());
        assertNotNull(result.getOrderNumber());
        assertTrue(result.getOrderNumber().matches("ORD-[0-9A-F]{8}"));
        assertEquals(new BigDecimal("40.0"), result.getTotalPrice());
        assertTrue(cart.getCartItems().isEmpty()); // Cart cleared

        verify(userRepository, times(1)).findById(1L);
        verify(cartRepository, times(1)).findByUserId(1L);
        verify(productRepository, times(1)).tryDecrementStock(10L, 2L);
        verify(productRepository, never()).save(any(Product.class));
        verify(orderRepository, times(1)).save(any(Order.class));
        verify(cartRepository, times(1)).save(cart);
    }

    @Test
    void createOrder_BlankPaymentMethod_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> orderService.createOrder(1L, new CreateOrderRequest("  ")));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrder_EmptyCart_ThrowsException() {
        cart.getCartItems().clear();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(1L, createRequest));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrder_NoAddress_ThrowsException() {
        user.setAddress(null);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(1L, createRequest));

        verify(productRepository, never()).tryDecrementStock(any(), anyLong());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrder_InsufficientStock_ThrowsException() {
        cartItem.setQuantity(15); // requests 15, stock is 10

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.tryDecrementStock(10L, 15L)).thenReturn(false);

        assertThrows(ConflictException.class, () -> orderService.createOrder(1L, createRequest));

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrder_DelistedProduct_ThrowsException() {
        product.setStatus(ProductStatus.DELISTED);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        assertThrows(ConflictException.class, () -> orderService.createOrder(1L, createRequest));
        verify(productRepository, never()).tryDecrementStock(any(), anyLong());

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrder_ReservesFullRequestedQuantity() {
        cartItem.setQuantity(10); // requests all 10 items in stock

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.tryDecrementStock(10L, 10L)).thenReturn(true);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder(1L, createRequest);

        assertNotNull(result);
        verify(productRepository).tryDecrementStock(10L, 10L);
    }

    @Test
    void updateOrderStatus_Success() {
        Order existingOrder = new Order();
        existingOrder.setId(1L);
        existingOrder.setStatus(OrderStatus.PENDING);

        UpdateOrderStatusRequest updateRequest = new UpdateOrderStatusRequest("PAID");

        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
        when(orderRepository.tryChangeStatus(1L, OrderStatus.PENDING, OrderStatus.PAID)).thenReturn(true);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.updateOrderStatus(1L, updateRequest);

        assertNotNull(result);
        assertEquals(OrderStatus.PAID, result.getStatus());
    }

    @Test
    void updateOrderStatus_CancelOrder_RestoresStock() {
        Product prod = new Product();
        prod.setId(10L);
        prod.setAvailableStock(5L);
        prod.setStatus(ProductStatus.OUT_OF_STOCK);

        OrderItem orderItem = new OrderItem();
        orderItem.setId(200L);
        orderItem.setProduct(prod);
        orderItem.setQuantity(3);

        Order existingOrder = new Order();
        existingOrder.setId(1L);
        existingOrder.setStatus(OrderStatus.PENDING);
        existingOrder.setOrderItems(List.of(orderItem));

        UpdateOrderStatusRequest updateRequest = new UpdateOrderStatusRequest("CANCELLED");

        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
        when(orderRepository.tryChangeStatus(1L, OrderStatus.PENDING, OrderStatus.CANCELLED)).thenReturn(true);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.updateOrderStatus(1L, updateRequest);

        assertNotNull(result);
        assertEquals(OrderStatus.CANCELLED, result.getStatus());
        verify(productRepository, times(1)).restoreStock(10L, 3L);
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateOrderStatus_CancelledToPaid_ThrowsConflict() {
        Order existingOrder = new Order();
        existingOrder.setId(1L);
        existingOrder.setStatus(OrderStatus.CANCELLED);

        UpdateOrderStatusRequest updateRequest = new UpdateOrderStatusRequest("PAID");

        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));

        assertThrows(InvalidOrderStatusTransitionException.class, () -> orderService.updateOrderStatus(1L, updateRequest));
        assertEquals(OrderStatus.CANCELLED, existingOrder.getStatus());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void updateOrderStatus_CancelDelivered_ThrowsAndDoesNotRestoreStock() {
        Product prod = new Product();
        prod.setId(10L);

        OrderItem orderItem = new OrderItem();
        orderItem.setProduct(prod);
        orderItem.setQuantity(3);

        Order existingOrder = new Order();
        existingOrder.setId(1L);
        existingOrder.setStatus(OrderStatus.DELIVERED);
        existingOrder.setOrderItems(List.of(orderItem));

        UpdateOrderStatusRequest updateRequest = new UpdateOrderStatusRequest("CANCELLED");

        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));

        assertThrows(InvalidOrderStatusTransitionException.class, () -> orderService.updateOrderStatus(1L, updateRequest));
        verify(productRepository, never()).restoreStock(anyLong(), anyLong());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void updateOrderStatus_SameStatus_IsNoOp() {
        Order existingOrder = new Order();
        existingOrder.setId(1L);
        existingOrder.setStatus(OrderStatus.CANCELLED);

        UpdateOrderStatusRequest updateRequest = new UpdateOrderStatusRequest("CANCELLED");

        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.updateOrderStatus(1L, updateRequest);

        assertEquals(OrderStatus.CANCELLED, result.getStatus());
        verify(productRepository, never()).restoreStock(anyLong(), anyLong());
    }

    @Test
    void updateOrderStatus_UnknownStatus_ThrowsException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(new Order()));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> orderService.updateOrderStatus(1L, new UpdateOrderStatusRequest("foo")));
        assertEquals("Invalid order status: foo", e.getMessage());
    }

    @Test
    void cancelOrder_Pending_CancelsAndRestoresStock() {
        OrderItem orderItem = new OrderItem();
        orderItem.setProduct(product);
        orderItem.setQuantity(3);
        Order existingOrder = new Order();
        existingOrder.setId(1L);
        existingOrder.setStatus(OrderStatus.PENDING);
        existingOrder.setOrderItems(List.of(orderItem));

        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
        when(orderRepository.tryChangeStatus(1L, OrderStatus.PENDING, OrderStatus.CANCELLED)).thenReturn(true);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(OrderStatus.CANCELLED, orderService.cancelOrder(1L).getStatus());
        verify(productRepository).restoreStock(10L, 3L);
    }

    @Test
    void cancelOrder_StatusChangedByParallelRequest_ThrowsAndDoesNotRestoreStock() {
        Order existingOrder = new Order();
        existingOrder.setId(1L);
        existingOrder.setStatus(OrderStatus.PENDING);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));
        when(orderRepository.tryChangeStatus(1L, OrderStatus.PENDING, OrderStatus.CANCELLED)).thenReturn(false);

        assertThrows(ConflictException.class, () -> orderService.cancelOrder(1L));
        verify(productRepository, never()).restoreStock(anyLong(), anyLong());
    }

    @Test
    void cancelOrder_AlreadyPaid_ThrowsConflict() {
        Order existingOrder = new Order();
        existingOrder.setStatus(OrderStatus.PAID);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(existingOrder));

        assertThrows(ConflictException.class, () -> orderService.cancelOrder(1L));
        assertEquals(OrderStatus.PAID, existingOrder.getStatus());
    }

    @Test
    void orderStatus_AllowedTransitions() {
        assertTrue(OrderStatus.PENDING.canTransitionTo(OrderStatus.PAID));
        assertTrue(OrderStatus.PENDING.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.PAID.canTransitionTo(OrderStatus.SHIPPED));
        assertTrue(OrderStatus.PAID.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.DELIVERED));

        assertFalse(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.PAID));
        assertFalse(OrderStatus.DELIVERED.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.PENDING.canTransitionTo(OrderStatus.SHIPPED));
    }

    @Test
    void getOrderById_Success() {
        Order order = new Order();
        order.setId(1L);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Order result = orderService.getOrderById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    void getOrdersByUserId_Success() {
        Order order = new Order();
        order.setId(1L);
        Pageable pageable = PageRequest.of(0, 10);

        when(orderRepository.findByUserId(1L, pageable)).thenReturn(new PageImpl<>(List.of(order)));

        Page<Order> result = orderService.getOrdersByUserId(1L, pageable);

        assertEquals(1, result.getContent().size());
        assertEquals(1L, result.getContent().getFirst().getId());
    }

    @Test
    void createOrder_UsesCurrentProductPrice_NotStoredCartPrice() {
        cartItem.setMomentPrice(new BigDecimal("0.01")); // tampered cart price must be ignored
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.tryDecrementStock(10L, 2L)).thenReturn(true);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder(1L, createRequest);

        assertEquals(new BigDecimal("40.0"), result.getTotalPrice());
        assertEquals(new BigDecimal("20.0"), result.getOrderItems().getFirst().getPricePerItem());
    }
}
