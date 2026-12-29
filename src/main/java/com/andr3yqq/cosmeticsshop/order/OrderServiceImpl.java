package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.cart.Cart;
import com.andr3yqq.cosmeticsshop.cart.CartItem;
import com.andr3yqq.cosmeticsshop.cart.CartRepository;
import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.product.Product;
import com.andr3yqq.cosmeticsshop.product.ProductRepository;
import com.andr3yqq.cosmeticsshop.product.ProductStatus;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Order createOrder(Long userId, CreateOrderRequest request) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null when creating an order.");
        }
        if (request == null || request.paymentMethod() == null || request.paymentMethod().trim().isEmpty()) {
            throw new IllegalArgumentException("Payment method is required.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Cart not found for user id: " + userId));

        cartRepository.fetchItems(cart);
        if (cart.getCartItems() == null || cart.getCartItems().isEmpty()) {
            throw new IllegalArgumentException("Cannot place order: Cart is empty.");
        }
        if (user.getAddress() == null) {
            throw new IllegalArgumentException("Cannot place order: Add a shipping address first.");
        }

        Order order = new Order();
        order.setUser(user);
        order.setPaymentMethod(request.paymentMethod());
        order.setShippingAddress(ShippingAddress.from(user.getAddress()));
        order.setStatus(OrderStatus.PENDING);
        order.setOrderNumber(generateOrderNumber());

        BigDecimal totalPrice = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        List<CartItem> cartItems = cart.getCartItems().stream()
                .sorted(Comparator.comparing(ci -> ci.getProduct() == null ? Long.MIN_VALUE : ci.getProduct().getId()))
                .toList();

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            if (product == null) {
                throw new IllegalArgumentException("Product not found for cart item.");
            }

            if (product.getStatus() == ProductStatus.DELISTED) {
                throw new ConflictException("Product is delisted: " + product.getName());
            }

            // Check and decrement in one atomic UPDATE; a read-then-write here lets concurrent orders oversell.
            if (!productRepository.tryDecrementStock(product.getId(), cartItem.getQuantity())) {
                throw new ConflictException("Insufficient stock for product: " + product.getName() +
                        ", requested: " + cartItem.getQuantity());
            }

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());
            BigDecimal itemPrice = product.getPrice();
            orderItem.setPricePerItem(itemPrice);
            orderItems.add(orderItem);

            totalPrice = totalPrice.add(itemPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }

        order.setTotalPrice(totalPrice);
        order.setOrderItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        // Clear the cart
        cart.getCartItems().clear();
        cart.setUpdatedAt(Instant.now());
        cartRepository.save(cart);

        return savedOrder;
    }

    @Override
    @Transactional
    public Order cancelOrder(Long id) {
        Order order = getOrderById(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Only pending orders can be cancelled.");
        }
        changeStatus(order, OrderStatus.CANCELLED);
        return orderRepository.save(order);
    }

    @Override
    @Transactional
    public Order updateOrderStatus(Long id, UpdateOrderStatusRequest request) {
        Order order = getOrderById(id);
        changeStatus(order, parseStatus(request.status()));
        return orderRepository.save(order);
    }

    private void changeStatus(Order order, OrderStatus newStatus) {
        OrderStatus currentStatus = order.getStatus();
        if (newStatus == currentStatus) {
            return;
        }
        if (!currentStatus.canTransitionTo(newStatus)) {
            throw new InvalidOrderStatusTransitionException(currentStatus, newStatus);
        }
        if (!orderRepository.tryChangeStatus(order.getId(), currentStatus, newStatus)) {
            throw new ConflictException("Order status was changed by another request. Reload the order and try again.");
        }
        if (newStatus == OrderStatus.CANCELLED && order.getOrderItems() != null) {
            for (OrderItem orderItem : order.getOrderItems()) {
                Product product = orderItem.getProduct();
                if (product != null) {
                    productRepository.restoreStock(product.getId(), orderItem.getQuantity());
                }
            }
        }
        order.setStatus(newStatus);
    }

    private static OrderStatus parseStatus(String status) {
        try {
            return OrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid order status: " + status);
        }
    }

    @Override
    public Order getOrderById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Order ID must not be null.");
        }
        return orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Order not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Order> getOrdersByUserId(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null.");
        }
        return withItems(orderRepository.findByUserId(userId, pageable));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Order> getAllOrders(Pageable pageable) {
        return withItems(orderRepository.findAll(pageable));
    }

    private Page<Order> withItems(Page<Order> orders) {
        if (orders.hasContent()) {
            orderRepository.fetchItems(orders.getContent());
        }
        return orders;
    }

    private String generateOrderNumber() {
        return "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
