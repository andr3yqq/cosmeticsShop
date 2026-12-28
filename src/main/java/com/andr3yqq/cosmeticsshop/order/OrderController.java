package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import com.andr3yqq.cosmeticsshop.user.CurrentUserService;
import com.andr3yqq.cosmeticsshop.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final CurrentUserService currentUserService;
    private final OrderMapper orderMapper;

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        User user = currentUserService.get();

        Order order = orderService.createOrder(user.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toOrderResponse(order));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Page<OrderResponse>> getMyOrders(Pageable pageable) {
        User user = currentUserService.get();

        Page<OrderResponse> orders = orderService.getOrdersByUserId(user.getId(), pageable)
                .map(orderMapper::toOrderResponse);
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        Order order = orderService.getOrderById(id);

        currentUserService.requireOwnerOrAdmin(order.getUser());

        return ResponseEntity.ok(orderMapper.toOrderResponse(order));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<OrderResponse>> getAllOrders(Pageable pageable) {
        currentUserService.requireAdmin();

        Page<OrderResponse> orders = orderService.getAllOrders(pageable)
                .map(orderMapper::toOrderResponse);
        return ResponseEntity.ok(orders);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OrderResponse> updateOrder(@PathVariable Long id, @Valid @RequestBody UpdateOrderRequest request) {
        Order existingOrder = orderService.getOrderById(id);

        currentUserService.requireOwnerOrAdmin(existingOrder.getUser());

        // Non-admin can only request to CANCEL their own PENDING order
        if (!currentUserService.isAdmin()) {
            if (!"CANCELLED".equalsIgnoreCase(request.status()) || existingOrder.getStatus() != OrderStatus.PENDING) {
                throw new ForbiddenException("You can only cancel your own pending orders.");
            }
        }

        Order updatedOrder = orderService.updateOrder(id, request);
        return ResponseEntity.ok(orderMapper.toOrderResponse(updatedOrder));
    }
}
