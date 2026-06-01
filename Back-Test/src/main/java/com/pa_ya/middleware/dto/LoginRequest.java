package com.pa_ya.middleware.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * DTO for the {@code POST /api/v1/mdl/auth/login} request body.
 */
@Data
public class LoginRequest {

    /** The user's login identifier. */
    @NotBlank(message = "username is required")
    private String username;

    /** The user's plain-text password (never logged). */
    @NotBlank(message = "password is required")
    private String password;
}
