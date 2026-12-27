package com.andr3yqq.cosmeticsshop.user;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class JwtRolesTest {

    @Test
    void from_AdminRole_ReturnsPrefixedRole() {
        Jwt jwt = jwt().claim(JwtRoles.CLAIM, List.of("admin")).build();

        assertEquals(List.of("ROLE_ADMIN"), JwtRoles.from(jwt));
    }

    @Test
    void from_RoleOrPermissionContainingAdmin_DoesNotGrantAdmin() {
        Jwt jwt = jwt()
                .claim(JwtRoles.CLAIM, List.of("NOT_ADMIN", "administrator-readonly"))
                .claim("roles", List.of("ADMIN"))
                .claim("permissions", List.of("ADMIN", "read:admin"))
                .build();

        assertFalse(JwtRoles.from(jwt).contains("ROLE_ADMIN"));
    }

    private Jwt.Builder jwt() {
        return Jwt.withTokenValue("token").header("alg", "none").subject("auth0|123");
    }
}
