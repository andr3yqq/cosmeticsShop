package com.andr3yqq.cosmeticsshop.user;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class JwtRoles {

    public static final String CLAIM = "https://cosmetics-shop.com/roles";

    private static final String PREFIX = "ROLE_";

    private JwtRoles() {
    }

    /**
     * @return whole role names in upper case with the {@code ROLE_} prefix, e.g. {@code ROLE_ADMIN}
     */
    public static List<String> from(Jwt jwt) {
        Object claim = jwt.getClaim(CLAIM);
        Collection<?> roles = claim instanceof Collection<?> values ? values
                : claim instanceof String value ? List.of(value)
                : List.of();
        return roles.stream()
                .filter(String.class::isInstance)
                .map(role -> ((String) role).toUpperCase(Locale.ROOT))
                .map(role -> role.startsWith(PREFIX) ? role : PREFIX + role)
                .toList();
    }
}
