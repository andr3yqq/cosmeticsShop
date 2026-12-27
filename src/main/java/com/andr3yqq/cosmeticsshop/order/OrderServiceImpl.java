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
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Order createOrder(Long userId, CreateOrderRequest request) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null when creating an order.");
        }
        if (request == null || request.getPaymentMethod() == null || request.getPaymentMethod().trim().isEmpty()) {
            throw new IllegalArgumentException("Payment method is required.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Cart not found for user id: " + userId));

        if (cart.getCartItems() == null || cart.getCartItems().isEmpty()) {
            throw new IllegalArgumentException("Cannot place order: Cart is empty.");
        }

        Order order = new Order();
        order.setUser(user);
        order.setPaymentMethod(request.getPaymentMethod());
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
        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);

        return savedOrder;
    }

    @Override
    @Transactional
    public Order updateOrder(OrderDTO orderDTO) {
        if (orderDTO == null || orderDTO.getId() == null) {
            throw new IllegalArgumentException("Order ID must not be null when updating an order.");
        }

        Order order = orderRepository.findById(orderDTO.getId())
                .orElseThrow(() -> new NotFoundException("Order not found with id: " + orderDTO.getId()));

        if (orderDTO.getStatus() != null) {
            OrderStatus newStatus;
            try {
                newStatus = OrderStatus.valueOf(orderDTO.getStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid order status: " + orderDTO.getStatus());
            }

            OrderStatus currentStatus = order.getStatus();
            if (newStatus != currentStatus) {
                if (!currentStatus.canTransitionTo(newStatus)) {
                    throw new InvalidOrderStatusTransitionException(currentStatus, newStatus);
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
        }

        if (orderDTO.getPaymentMethod() != null && !orderDTO.getPaymentMethod().trim().isEmpty()) {
            order.setPaymentMethod(orderDTO.getPaymentMethod());
        }

        return orderRepository.save(order);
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
    public Page<Order> getOrdersByUserId(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null.");
        }
        return orderRepository.findByUserId(userId, pageable);
    }

    @Override
    public BigDecimal getFullOrderPrice(OrderDTO orderDTO) {
        if (orderDTO == null || orderDTO.getOrderItems() == null) {
            return BigDecimal.ZERO;
        }
        return orderDTO.getOrderItems().stream()
                .map(item -> {
                    if (item.getProductId() == null) {
                        throw new IllegalArgumentException("Product ID must not be null.");
                    }
                    if (item.getQuantity() == null || item.getQuantity() <= 0) {
                        throw new IllegalArgumentException("Quantity must be greater than zero.");
                    }
                    Product product = productRepository.findById(item.getProductId())
                            .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + item.getProductId()));
                    return product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }

    private String generateOrderNumber() {
        return "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
