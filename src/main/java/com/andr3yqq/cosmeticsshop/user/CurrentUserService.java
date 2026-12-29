package com.andr3yqq.cosmeticsshop.user;

import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserService userService;

    public User get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AuthenticationCredentialsNotFoundException("Authentication is required.");
        }
        User user = userService.getOrCreateUserFromJwt(jwt);
        if (!user.isActive()) {
            throw new ForbiddenException("Account is deactivated.");
        }
        return user;
    }

    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public void requireAdmin() {
        if (!isAdmin()) {
            throw new ForbiddenException("Access denied.");
        }
    }

    public User requireOwnerOrAdmin(User owner) {
        User user = get();
        if (!isAdmin() && (owner == null || !user.getId().equals(owner.getId()))) {
            throw new ForbiddenException("Access denied.");
        }
        return user;
    }
}
