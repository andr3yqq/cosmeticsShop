package com.andr3yqq.cosmeticsshop.user;

import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserResponseDTO> getMe() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof Jwt)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Jwt jwt = (Jwt) principal;
        User user = userService.getOrCreateUserFromJwt(jwt);
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User profile retrieved successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @PutMapping("/update")
    public ResponseEntity<UserResponseDTO> updateUser(@Valid @RequestBody UserDTO userDto) {
        User existingUser = userService.getUserById(userDto.getId());
        if (!isSelfOrAdmin(existingUser)) {
            throw new ForbiddenException("Access denied.");
        }
        User user = userService.updateUser(userDto);
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User updated successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id) {
        User user = userService.getUserById(id);
        if (!isSelfOrAdmin(user)) {
            throw new ForbiddenException("Access denied.");
        }
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User retrieved successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<UserResponseDTO> getUserByEmail(@PathVariable String email) {
        if (!isSelfOrAdmin(email)) {
            throw new ForbiddenException("Access denied.");
        }
        User user = userService.getUserByEmail(email);
        UserResponseDTO userResponseDTO = mapToResponseDTO(user, "User retrieved successfully");
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping
    public ResponseEntity<Page<UserResponseDTO>> getAllUsers(Pageable pageable) {
        if (!isAdmin()) {
            throw new ForbiddenException("Access denied.");
        }
        Page<UserResponseDTO> responseDTOs = userService.getAllUsers(pageable)
                .map(user -> mapToResponseDTO(user, "User retrieved"));
        return ResponseEntity.ok(responseDTOs);
    }



    @GetMapping("/{id}/role")
    public ResponseEntity<RoleDTO> getUserRole(@PathVariable Long id) {
        User existingUser = userService.getUserById(id);
        if (!isSelfOrAdmin(existingUser)) {
            throw new ForbiddenException("Access denied.");
        }
        Role role = userService.getUserRole(id);
        RoleDTO roleDTO = new RoleDTO(role.getId(), role.getName(), role.getCreatedAt(), role.getUpdatedAt());
        return ResponseEntity.ok(roleDTO);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<UserResponseDTO> deleteUser(@PathVariable Long id) {
        User existingUser = userService.getUserById(id);
        if (!isSelfOrAdmin(existingUser)) {
            throw new ForbiddenException("Access denied.");
        }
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

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;

        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private boolean isSelfOrAdmin(User user) {
        if (user == null) return false;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return true;

        Object principal = authentication.getPrincipal();
        if (principal instanceof Jwt) {
            User activeUser = userService.getOrCreateUserFromJwt((Jwt) principal);
            if (activeUser != null && activeUser.getId().equals(user.getId())) {
                return true;
            }
        }

        String currentEmail = authentication.getName();
        return currentEmail != null && currentEmail.equalsIgnoreCase(user.getEmail());
    }

    private boolean isSelfOrAdmin(String email) {
        if (email == null) return false;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return true;

        Object principal = authentication.getPrincipal();
        if (principal instanceof Jwt) {
            User activeUser = userService.getOrCreateUserFromJwt((Jwt) principal);
            if (activeUser != null && activeUser.getEmail().equalsIgnoreCase(email)) {
                return true;
            }
        }

        String currentEmail = authentication.getName();
        return currentEmail != null && currentEmail.equalsIgnoreCase(email);
    }
}
