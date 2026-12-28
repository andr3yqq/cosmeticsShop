package com.andr3yqq.cosmeticsshop.user;

import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CurrentUserService currentUserService;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMe() {
        User user = currentUserService.get();
        String role = currentUserService.isAdmin() ? "ROLE_ADMIN" : "ROLE_USER";
        return ResponseEntity.ok(toResponse(user, role));
    }

    @PutMapping("/update")
    public ResponseEntity<UserResponse> updateUser(@Valid @RequestBody UpdateUserRequest request) {
        User existingUser = userService.getUserById(request.id());
        currentUserService.requireOwnerOrAdmin(existingUser);
        User user = userService.updateUser(request);
        return ResponseEntity.ok(toResponse(user, null));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        User user = userService.getUserById(id);
        currentUserService.requireOwnerOrAdmin(user);
        return ResponseEntity.ok(toResponse(user, null));
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<UserResponse> getUserByEmail(@PathVariable String email) {
        if (!currentUserService.isAdmin() && !email.equalsIgnoreCase(currentUserService.get().getEmail())) {
            throw new ForbiddenException("Access denied.");
        }
        User user = userService.getUserByEmail(email);
        return ResponseEntity.ok(toResponse(user, null));
    }

    @GetMapping
    public ResponseEntity<Page<UserResponse>> getAllUsers(Pageable pageable) {
        currentUserService.requireAdmin();
        Page<UserResponse> users = userService.getAllUsers(pageable)
                .map(user -> toResponse(user, null));
        return ResponseEntity.ok(users);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        User existingUser = userService.getUserById(id);
        currentUserService.requireOwnerOrAdmin(existingUser);
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    private UserResponse toResponse(User user, String role) {
        Long addressId = user.getAddress() != null ? user.getAddress().getId() : null;
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                addressId,
                user.getFirstName(),
                user.getLastName(),
                user.getPhoneNumber(),
                role,
                user.isActive()
        );
    }
}
