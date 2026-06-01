package com.pa_ya.middleware.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO returned after a successful login or token refresh.
 *
 * <p>The {@code accessToken} is also sent in the {@code Authorization} response header.
 * The {@code refreshToken} is delivered via an {@code HttpOnly, SameSite=Strict} cookie.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    /** JWT access token (also present in Authorization header). */
    private String accessToken;

    /** Token type, always "Bearer". */
    private String tokenType;

    /** Access token expiration in milliseconds. */
    private long expiresIn;
}
