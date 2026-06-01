package com.pa_ya.middleware.service;

import com.pa_ya.middleware.config.JwtProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link IpBanService} covering the ban lifecycle (RNF-07).
 */
@ExtendWith(MockitoExtension.class)
class IpBanServiceTest {

    @Mock private RedisTemplate<String, String> redisTemplate;
    @Mock private JwtProperties                 jwtProperties;
    @Mock private ValueOperations<String, String> valueOps;

    @InjectMocks
    private IpBanService ipBanService;

    @Test
    @DisplayName("isBanned returns true when ban key exists in Redis")
    void isBanned_keyExists_returnsTrue() {
        when(redisTemplate.hasKey("ip_banned:1.2.3.4")).thenReturn(true);
        assertThat(ipBanService.isBanned("1.2.3.4")).isTrue();
    }

    @Test
    @DisplayName("isBanned returns false when ban key does not exist")
    void isBanned_keyAbsent_returnsFalse() {
        when(redisTemplate.hasKey("ip_banned:1.2.3.4")).thenReturn(false);
        assertThat(ipBanService.isBanned("1.2.3.4")).isFalse();
    }

    @Test
    @DisplayName("recordFailure bans the IP after the 3rd failure")
    void recordFailure_thirdAttempt_bansIp() {
        when(jwtProperties.getTimeExceptionBan()).thenReturn(300_000L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        // First two calls return 1 and 2, third returns 3 (threshold)
        when(valueOps.increment("ip_fail_count:5.5.5.5")).thenReturn(3L);

        ipBanService.recordFailure("5.5.5.5");

        verify(valueOps).set(eq("ip_banned:5.5.5.5"), eq("banned"), any(Duration.class));
        verify(redisTemplate).delete("ip_fail_count:5.5.5.5");
    }

    @Test
    @DisplayName("recordFailure does not ban IP below threshold")
    void recordFailure_belowThreshold_doesNotBan() {
        when(jwtProperties.getTimeExceptionBan()).thenReturn(300_000L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment("ip_fail_count:5.5.5.5")).thenReturn(1L);

        ipBanService.recordFailure("5.5.5.5");

        verify(valueOps, never()).set(eq("ip_banned:5.5.5.5"), any(), any(Duration.class));
    }

    @Test
    @DisplayName("resetFailures deletes the fail count key")
    void resetFailures_deletesKey() {
        ipBanService.resetFailures("9.9.9.9");
        verify(redisTemplate).delete("ip_fail_count:9.9.9.9");
    }
}
