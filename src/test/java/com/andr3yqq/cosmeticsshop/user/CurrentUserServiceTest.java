package com.andr3yqq.cosmeticsshop.user;

import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CurrentUserServiceTest {

    private final UserService userService = mock(UserService.class);
    private final CurrentUserService currentUserService = new CurrentUserService(userService);
    private final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("auth0|1").build();
    private final User user = userWithId(1L);

    @BeforeEach
    void setUp() {
        when(userService.getOrCreateUserFromJwt(jwt)).thenReturn(user);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void get_ReturnsUserOfJwt() {
        authenticate(jwt, "ROLE_USER");

        assertSame(user, currentUserService.get());
    }

    @Test
    void get_DeactivatedUser_IsForbidden() {
        user.setActive(false);
        authenticate(jwt, "ROLE_USER");

        assertThrows(ForbiddenException.class, currentUserService::get);
    }

    @Test
    void get_WithoutJwt_Throws() {
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUserService::get);

        authenticate("anonymousUser", "ROLE_ANONYMOUS");
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUserService::get);
    }

    @Test
    void requireAdmin_ChecksExactAuthority() {
        assertThrows(ForbiddenException.class, currentUserService::requireAdmin);

        authenticate(jwt, "ROLE_NOT_ADMIN");
        assertThrows(ForbiddenException.class, currentUserService::requireAdmin);

        authenticate(jwt, "ROLE_ADMIN");
        assertDoesNotThrow(currentUserService::requireAdmin);
    }

    @Test
    void requireOwnerOrAdmin_User_OnlyOwnResources() {
        authenticate(jwt, "ROLE_USER");

        assertSame(user, currentUserService.requireOwnerOrAdmin(userWithId(1L)));
        assertThrows(ForbiddenException.class, () -> currentUserService.requireOwnerOrAdmin(userWithId(2L)));
        assertThrows(ForbiddenException.class, () -> currentUserService.requireOwnerOrAdmin(null));
    }

    @Test
    void requireOwnerOrAdmin_Admin_AnyResource() {
        authenticate(jwt, "ROLE_ADMIN");

        assertSame(user, currentUserService.requireOwnerOrAdmin(userWithId(2L)));
    }

    private void authenticate(Object principal, String role) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(principal, null, role));
    }

    private static User userWithId(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}
