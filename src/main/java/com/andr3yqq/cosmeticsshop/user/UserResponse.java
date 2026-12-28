package com.andr3yqq.cosmeticsshop.user;

import com.fasterxml.jackson.annotation.JsonInclude;

public record UserResponse(
        Long id,
        String email,
        Long addressId,
        String firstName,
        String lastName,
        String phoneNumber,
        // only known for the caller (from the JWT), so it is left out for other users
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String role,
        boolean active
) {
}
