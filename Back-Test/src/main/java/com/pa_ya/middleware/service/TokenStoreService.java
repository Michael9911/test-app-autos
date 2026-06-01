package com.pa_ya.middleware.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/**
 * Service for managing refresh tokens and user cache in Redis (RF-15, RNF-15, RNF-16).
 *
 * <p>Key conventions:
 * <ul>
 *   <li>{@code refresh_tokens:{userId}} — active refresh token value</li>
 *   <li>{@code revoked_refresh_tokens:{token}} — revoked tokens set (RF-19)</li>
 *   <li>{@code user_cache:{username}} — cached user roles string (RNF-16)</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenStoreService {

    private static final String REFRESH_PREFIX  = "refresh_tokens:";
    private static final String REVOKED_PREFIX  = "revoked_refresh_tokens:";
    private static final String USER_CACHE_PREFIX = "user_cache:";

    private final RedisTemplate<String, String> redisTemplate;

    // -------------------------------------------------------------------------
    // Refresh token management
    // -------------------------------------------------------------------------

    /**
     * Stores a refresh token for a user with the specified TTL (RF-15).
     *
     * @param userId       the user's ID (used as key suffix)
     * @param refreshToken the JWT refresh token string
     * @param ttl          time-to-live duration
     */
    public void saveRefreshToken(Long userId, String refreshToken, Duration ttl) {
        String key = REFRESH_PREFIX + userId;
        redisTemplate.opsForValue().set(key, refreshToken, ttl);
        log.info("Stored refresh token for userId={}", userId);
    }

    /**
     * Retrieves the active refresh token for a user.
     *
     * @param userId the user's ID
     * @return an {@link Optional} containing the stored token, or empty if absent
     */
    public Optional<String> getRefreshToken(Long userId) {
        String value = redisTemplate.opsForValue().get(REFRESH_PREFIX + userId);
        return Optional.ofNullable(value);
    }

    /**
     * Deletes the active refresh token for a user (used during rotation or revoke).
     *
     * @param userId the user's ID
     */
    public void deleteRefreshToken(Long userId) {
        redisTemplate.delete(REFRESH_PREFIX + userId);
        log.info("Deleted refresh token for userId={}", userId);
    }

    // -------------------------------------------------------------------------
    // Token revocation
    // -------------------------------------------------------------------------

    /**
     * Marks a refresh token as revoked (RF-17, RF-19).
     *
     * <p>The revocation entry is kept in Redis with the same TTL as the original
     * token so that it auto-expires after the token would have expired anyway.</p>
     *
     * @param token the refresh token string to revoke
     * @param ttl   remaining time-to-live of the original token
     */
    public void revokeToken(String token, Duration ttl) {
        String key = REVOKED_PREFIX + token;
        redisTemplate.opsForValue().set(key, "revoked", ttl);
        log.info("Revoked refresh token (prefix stored)");
    }

    /**
     * Checks whether a refresh token has been revoked (RF-21).
     *
     * @param token the refresh token string
     * @return {@code true} if the token is revoked
     */
    public boolean isTokenRevoked(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(REVOKED_PREFIX + token));
    }

    // -------------------------------------------------------------------------
    // User caching (RNF-16)
    // -------------------------------------------------------------------------

    /**
     * Caches the user's roles string in Redis to avoid repeated DB queries.
     *
     * @param username the username key
     * @param roles    comma-separated roles string
     * @param ttl      cache TTL
     */
    public void cacheUserRoles(String username, String roles, Duration ttl) {
        redisTemplate.opsForValue().set(USER_CACHE_PREFIX + username, roles, ttl);
    }

    /**
     * Retrieves cached user roles from Redis.
     *
     * @param username the username key
     * @return an {@link Optional} with the cached roles, or empty if not cached
     */
    public Optional<String> getCachedUserRoles(String username) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(USER_CACHE_PREFIX + username));
    }

    /**
     * Evicts the cached user roles entry.
     *
     * @param username the username key
     */
    public void evictUserCache(String username) {
        redisTemplate.delete(USER_CACHE_PREFIX + username);
    }
}
