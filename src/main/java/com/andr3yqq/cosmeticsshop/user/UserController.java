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
    public ResponseEntity<UserResponseDTO> getMe() {
        User user = currentUserService.get();
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User profile retrieved successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @PutMapping("/update")
    public ResponseEntity<UserResponseDTO> updateUser(@Valid @RequestBody UserDTO userDto) {
        User existingUser = userService.getUserById(userDto.getId());
        currentUserService.requireOwnerOrAdmin(existingUser);
        User user = userService.updateUser(userDto);
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User updated successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id) {
        User user = userService.getUserById(id);
        currentUserService.requireOwnerOrAdmin(user);
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User retrieved successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<UserResponseDTO> getUserByEmail(@PathVariable String email) {
        if (!currentUserService.isAdmin() && !email.equalsIgnoreCase(currentUserService.get().getEmail())) {
            throw new ForbiddenException("Access denied.");
        }
        User user = userService.getUserByEmail(email);
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User retrieved successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping
    public ResponseEntity<Page<UserResponseDTO>> getAllUsers(Pageable pageable) {
        currentUserService.requireAdmin();
        Page<UserResponseDTO> responseDTOs = userService.getAllUsers(pageable)
                .map(user -> mapToResponseDTO(user, "User retrieved"));
        return ResponseEntity.ok(responseDTOs);
    }

    @GetMapping("/{id}/role")
    public ResponseEntity<RoleDTO> getUserRole(@PathVariable Long id) {
        User existingUser = userService.getUserById(id);
        currentUserService.requireOwnerOrAdmin(existingUser);
        Role role = userService.getUserRole(id);
        RoleDTO roleDTO = new RoleDTO(role.getId(), role.getName(), role.getCreatedAt(), role.getUpdatedAt());
        return ResponseEntity.ok(roleDTO);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<UserResponseDTO> deleteUser(@PathVariable Long id) {
        User existingUser = userService.getUserById(id);
        currentUserService.requireOwnerOrAdmin(existingUser);
        userService.deleteUser(id);
        UserResponseDTO responseDTO = new UserResponseDTO();
        responseDTO.setMessage("User deleted successfully.");
        return ResponseEntity.ok(responseDTO);
    }

    private UserResponseDTO mapToResponseDTO(User user, String message) {
        if (user == null) return null;
        Long addressId = user.getAddress() != null ? user.getAddress().getId() : null;
        String roleName = user.getRole() != null ? user.getRole().getName() : null;

        return new UserResponseDTO(
                user.getId(),
                user.getEmail(),
                addressId,
                user.getFirstName(),
                user.getLastName(),
                user.getPhoneNumber(),
                roleName,
                user.isActive(),
                message
        );
    }
}
