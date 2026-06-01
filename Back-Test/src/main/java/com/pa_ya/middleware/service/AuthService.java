package com.pa_ya.middleware.service;

import com.pa_ya.middleware.config.JwtProperties;
import com.pa_ya.middleware.entity.UserEntity;
import com.pa_ya.middleware.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Core authentication service handling login, token refresh, and token revocation (RF-06, RF-17, RF-19).
 *
 * <p>Adheres to OWASP Token Management (RNF-19) and RFC 6750 (RNF-22).</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository    userRepository;
    private final PasswordEncoder   passwordEncoder;
    private final JwtService        jwtService;
    private final TokenStoreService tokenStoreService;
    private final JwtProperties     jwtProperties;
    private final StringRedisTemplate redisTemplate;

    /**
     * Authenticates a user against PostgreSQL and issues access + refresh tokens (RF-06, RF-07).
     *
     * <p>On success, the refresh token is stored in Redis (RF-15) and user roles are cached (RNF-16).</p>
     *
     * @param username plain-text username
     * @param password plain-text password
     * @return a pair of [accessToken, refreshToken] if credentials are valid
     * @throws AuthException if the user is not found or the password does not match
     */
    public TokenPair login(String username, String password) {
        UserEntity user = userRepository.findByUsernameAndEnabledTrue(username)
                .orElseThrow(() -> new AuthException("Invalid credentials"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            log.warn("Password mismatch for username={}", username);
            throw new AuthException("Invalid credentials");
        }

        List<String> roles = parseRoles(user.getRoles());
        String accessToken  = jwtService.generateAccessToken(user.getId().toString(), roles);
        String refreshToken = jwtService.generateRefreshToken(user.getId().toString(), roles);

        // Store refresh token in Redis (RF-15)
        tokenStoreService.saveRefreshToken(user.getId(), refreshToken,
                Duration.ofMillis(jwtProperties.getRtExpirationMs()));

        // Cache user roles (RNF-16)
        tokenStoreService.cacheUserRoles(user.getId().toString(), user.getRoles(),
                Duration.ofMillis(jwtProperties.getRtExpirationMs()));

        log.info("User '{}' authenticated successfully", username);

        String refreshTokenKey = "refresh_tokens:" + user.getId();
        redisTemplate.opsForValue().set(refreshTokenKey, refreshToken, 7, TimeUnit.DAYS);

        return new TokenPair(accessToken, refreshToken);
    }

    /**
     * Performs a refresh-token rotation: validates the old token, revokes it,
     * issues new access + refresh tokens, and stores the new refresh token (RF-17, RF-21).
     *
     * @param refreshToken the refresh token from the HttpOnly cookie
     * @return a new {@link TokenPair}
     * @throws AuthException if the token is invalid, expired, or revoked
     */
    public TokenPair refresh(String refreshToken) {
        if (!jwtService.validateToken(refreshToken)) {
            log.warn("Failed refresh token attempt: token invalid or expired");
            throw new AuthException("Invalid or expired refresh token");
        }

        if (tokenStoreService.isTokenRevoked(refreshToken)) {
            log.warn("Failed refresh token attempt: token is revoked");
            throw new AuthException("Refresh token has been revoked");
        }

        String username = jwtService.extractSubject(refreshToken);
        List<String> roles = jwtService.extractRoles(refreshToken);

        // Revoke old refresh token
        long remaining = Math.max(
                jwtService.extractExpiration(refreshToken).getTime() - System.currentTimeMillis(), 0);
        tokenStoreService.revokeToken(refreshToken, Duration.ofMillis(remaining));

        // Find user to get ID for Redis key
        UserEntity user = userRepository.findByUsernameAndEnabledTrue(username)
                .orElseThrow(() -> new AuthException("User not found"));
        tokenStoreService.deleteRefreshToken(user.getId());

        // Issue new tokens
        String newAccess  = jwtService.generateAccessToken(username, roles);
        String newRefresh = jwtService.generateRefreshToken(username, roles);

        tokenStoreService.saveRefreshToken(user.getId(), newRefresh,
                Duration.ofMillis(jwtProperties.getRtExpirationMs()));

        log.info("Refresh token rotated for user '{}'", username);
        return new TokenPair(newAccess, newRefresh);
    }

    /**
     * Revokes the provided refresh token, marking it as revoked in Redis (RF-19).
     *
     * @param refreshToken the refresh token to revoke
     * @throws AuthException if the token is not valid or not found in Redis
     */
    public void revoke(String refreshToken) {
        if (!jwtService.validateToken(refreshToken)) {
            throw new AuthException("Invalid refresh token");
        }

        String username = jwtService.extractSubject(refreshToken);
        UserEntity user = userRepository.findByUsernameAndEnabledTrue(username)
                .orElseThrow(() -> new AuthException("User not found"));

        Optional<String> stored = tokenStoreService.getRefreshToken(user.getId());
        if (stored.isEmpty()) {
            throw new AuthException("Refresh token not found or already revoked");
        }

        long remaining = Math.max(
                jwtService.extractExpiration(refreshToken).getTime() - System.currentTimeMillis(), 0);
        tokenStoreService.revokeToken(refreshToken, Duration.ofMillis(remaining));
        tokenStoreService.deleteRefreshToken(user.getId());

        log.info("Refresh token revoked for user '{}'", username);
    }

    /**
     * Simple value object holding an access + refresh token pair.
     */
    public record TokenPair(String accessToken, String refreshToken) {}

    /**
     * Exception thrown when authentication fails for business reasons
     * (wrong credentials, revoked token, etc.).
     */
    public static class AuthException extends RuntimeException {
        public AuthException(String message) {
            super(message);
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Parses a comma-separated roles string into a list.
     *
     * @param roles comma-separated role string
     * @return list of individual role strings
     */
    private List<String> parseRoles(String roles) {
        return Arrays.asList(roles.split(","));
    }
}
