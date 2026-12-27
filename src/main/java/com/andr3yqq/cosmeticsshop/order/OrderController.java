package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;
    private final OrderMapper orderMapper;

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OrderDTO> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        User user = getAuthenticatedUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!hasRequiredRole(user)) {
            throw new ForbiddenException("Access denied.");
        }

        Order order = orderService.createOrder(user.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toOrderDTO(order));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Page<OrderDTO>> getMyOrders(Pageable pageable) {
        User user = getAuthenticatedUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!hasRequiredRole(user)) {
            throw new ForbiddenException("Access denied.");
        }

        Page<OrderDTO> orders = orderService.getOrdersByUserId(user.getId(), pageable)
                .map(orderMapper::toOrderDTO);
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OrderDTO> getOrderById(@PathVariable Long id) {
        User user = getAuthenticatedUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!hasRequiredRole(user)) {
            throw new ForbiddenException("Access denied.");
        }

        Order order = orderService.getOrderById(id);

        if (!isOwnerOrAdmin(user, order)) {
            throw new ForbiddenException("Access denied.");
        }

        return ResponseEntity.ok(orderMapper.toOrderDTO(order));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<OrderDTO>> getAllOrders(Pageable pageable) {
        User user = getAuthenticatedUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!isAdmin(user)) {
            throw new ForbiddenException("Access denied.");
        }

        Page<OrderDTO> orders = orderService.getAllOrders(pageable)
                .map(orderMapper::toOrderDTO);
        return ResponseEntity.ok(orders);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OrderDTO> updateOrder(@PathVariable Long id, @Valid @RequestBody OrderDTO orderDTO) {
        User user = getAuthenticatedUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!hasRequiredRole(user)) {
            throw new ForbiddenException("Access denied.");
        }

        Order existingOrder = orderService.getOrderById(id);

        boolean isUserAdmin = isAdmin(user);
        boolean isOwner = existingOrder.getUser() != null && user.getId().equals(existingOrder.getUser().getId());

        if (!isUserAdmin && !isOwner) {
            throw new ForbiddenException("Access denied.");
        }

        // Non-admin can only request to CANCEL their own PENDING order
        if (!isUserAdmin) {
            if (!"CANCELLED".equalsIgnoreCase(orderDTO.getStatus()) || existingOrder.getStatus() != OrderStatus.PENDING) {
                throw new ForbiddenException("You can only cancel your own pending orders.");
            }
        }

        orderDTO.setId(id);
        Order updatedOrder = orderService.updateOrder(orderDTO);
        return ResponseEntity.ok(orderMapper.toOrderDTO(updatedOrder));
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return null;

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof Jwt)) return null;

        return userService.getOrCreateUserFromJwt((Jwt) principal);
    }

    private boolean hasRequiredRole(User user) {
        if (user == null || user.getRole() == null) return false;
        String roleName = user.getRole().getName();
        return "ROLE_USER".equals(roleName) || "ROLE_ADMIN".equals(roleName);
    }

    private boolean isAdmin(User user) {
        return user != null && user.getRole() != null && "ROLE_ADMIN".equals(user.getRole().getName());
    }

    private boolean isOwnerOrAdmin(User user, Order order) {
        if (user == null || order == null) return false;
        if (isAdmin(user)) return true;
        return order.getUser() != null && user.getId().equals(order.getUser().getId());
    }
}
