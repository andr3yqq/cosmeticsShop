package com.andr3yqq.cosmeticsshop.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * {@code email} and {@code active} are only applied when the caller is an admin.
 */
public record UpdateUserRequest(
        @NotNull(message = "User ID cannot be null")
        Long id,
        @Email(message = "Email must be valid")
        String email,
        @Size(min = 3, max = 30, message = "First name must be between 3 and 30 characters")
        String firstName,
        @Size(min = 3, max = 30, message = "Last name must be between 3 and 30 characters")
        String lastName,
        String phoneNumber,
        Boolean active
) {
}
