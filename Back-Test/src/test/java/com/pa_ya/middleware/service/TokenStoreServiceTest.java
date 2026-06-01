package com.pa_ya.middleware.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link TokenStoreService} (RNF-07).
 */
@ExtendWith(MockitoExtension.class)
class TokenStoreServiceTest {

    @Mock private RedisTemplate<String, String> redisTemplate;
    @Mock private ValueOperations<String, String> valueOps;

    @InjectMocks
    private TokenStoreService tokenStoreService;

    @Test
    @DisplayName("saveRefreshToken stores token under correct key with TTL")
    void saveRefreshToken_storesWithTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        tokenStoreService.saveRefreshToken(42L, "my-refresh-token", Duration.ofDays(7));
        verify(valueOps).set("refresh_tokens:42", "my-refresh-token", Duration.ofDays(7));
    }

    @Test
    @DisplayName("getRefreshToken returns empty Optional when key absent")
    void getRefreshToken_absent_returnsEmpty() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("refresh_tokens:42")).thenReturn(null);
        assertThat(tokenStoreService.getRefreshToken(42L)).isEmpty();
    }

    @Test
    @DisplayName("getRefreshToken returns token when key present")
    void getRefreshToken_present_returnsToken() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("refresh_tokens:42")).thenReturn("stored-token");
        Optional<String> result = tokenStoreService.getRefreshToken(42L);
        assertThat(result).contains("stored-token");
    }

    @Test
    @DisplayName("deleteRefreshToken calls Redis delete")
    void deleteRefreshToken_deletesKey() {
        tokenStoreService.deleteRefreshToken(1L);
        verify(redisTemplate).delete("refresh_tokens:1");
    }

    @Test
    @DisplayName("revokeToken stores revoked marker")
    void revokeToken_storesRevokedMarker() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        tokenStoreService.revokeToken("tok", Duration.ofHours(1));
        verify(valueOps).set("revoked_refresh_tokens:tok", "revoked", Duration.ofHours(1));
    }

    @Test
    @DisplayName("isTokenRevoked returns true when revoked key exists")
    void isTokenRevoked_keyExists_returnsTrue() {
        when(redisTemplate.hasKey("revoked_refresh_tokens:tok")).thenReturn(true);
        assertThat(tokenStoreService.isTokenRevoked("tok")).isTrue();
    }

    @Test
    @DisplayName("isTokenRevoked returns false when revoked key absent")
    void isTokenRevoked_keyAbsent_returnsFalse() {
        when(redisTemplate.hasKey("revoked_refresh_tokens:tok")).thenReturn(false);
        assertThat(tokenStoreService.isTokenRevoked("tok")).isFalse();
    }

    @Test
    @DisplayName("cacheUserRoles stores roles with TTL")
    void cacheUserRoles_storesRoles() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        tokenStoreService.cacheUserRoles("alice", "ROLE_USER", Duration.ofHours(1));
        verify(valueOps).set("user_cache:alice", "ROLE_USER", Duration.ofHours(1));
    }

    @Test
    @DisplayName("getCachedUserRoles returns cached value")
    void getCachedUserRoles_present_returnsCached() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("user_cache:alice")).thenReturn("ROLE_USER");
        assertThat(tokenStoreService.getCachedUserRoles("alice")).contains("ROLE_USER");
    }
}
