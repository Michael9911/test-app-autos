package com.pa_ya.middleware.service;

import com.pa_ya.middleware.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Service that tracks failed 401 responses per IP and bans IPs that exceed
 * the allowed threshold (RF-13).
 *
 * <p>Redis keys used:
 * <ul>
 *   <li>{@code ip_fail_count:{ip}} — failure counter with short TTL</li>
 *   <li>{@code ip_banned:{ip}} — ban marker with configurable TTL from {@code JWT_TIME_EXCEPTION_BAN}</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IpBanService {

    private static final String FAIL_COUNT_PREFIX = "ip_fail_count:";
    private static final String BANNED_PREFIX      = "ip_banned:";
    private static final int    BAN_THRESHOLD      = 3;

    private final RedisTemplate<String, String> redisTemplate;
    private final JwtProperties jwtProperties;

    @Value("${jwt.time-exception-ban}")
    private long banDurationMs;


    /**
     * Returns {@code true} if the given IP is currently banned.
     *
     * @param ip the client's remote address
     * @return {@code true} if banned
     */
    public boolean isBanned(String ip) {
        try {
            String blockKey = BANNED_PREFIX + ip;
            return Boolean.TRUE.equals(redisTemplate.hasKey(blockKey));
        } catch (RedisConnectionFailureException e) {
            log.warn("Redis unavailable while checking banned status for IP={}, assuming not banned", ip);
            return false;
        } catch (Exception e) {
            log.error("Unexpected error checking banned status for IP={}: {}", ip, e.getMessage());
            return false;
        }
    }

    /**
     * Records a failed authentication attempt for the IP.
     * If the failure count reaches the threshold ({@value BAN_THRESHOLD}),
     * the IP is banned for {@code JWT_TIME_EXCEPTION_BAN} milliseconds.
     *
     * @param ip the client's remote address
     */
    public void recordFailure(String ip) {
        try {
            String attemptsKey = FAIL_COUNT_PREFIX + ip;
            Long attempts = redisTemplate.opsForValue().increment(attemptsKey, 1L);
            // Ensure a TTL on the failure key so it doesn't live forever
            redisTemplate.expire(attemptsKey, banDurationMs, TimeUnit.MILLISECONDS);

            if (attempts != null && attempts >= BAN_THRESHOLD) {
                String blockKey = BANNED_PREFIX + ip;
                redisTemplate.opsForValue().set(blockKey, "blocked", banDurationMs, TimeUnit.MILLISECONDS);
                log.warn("IP {} has been banned for {}ms due to repeated auth failures", ip, banDurationMs);
            } else {
                log.warn("Failed auth attempt #{} from IP={}", attempts, ip);
            }
        } catch (RedisConnectionFailureException e) {
            log.warn("Redis unavailable, cannot record failure for IP={}", ip);
        } catch (Exception e) {
            log.error("Unexpected error recording failure for IP={}: {}", ip, e.getMessage());
        }
    }

    /**
     * Resets the failure counter for an IP after a successful authentication.
     *
     * @param ip the client's remote address
     */
    public void resetFailures(String ip) {
        redisTemplate.delete(FAIL_COUNT_PREFIX + ip);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Bans the given IP by writing a ban marker in Redis with a TTL
     * equal to {@code JWT_TIME_EXCEPTION_BAN}.
     *
     * @param ip the IP to ban
     */
    private void banIp(String ip) {
        Duration banDuration = Duration.ofMillis(jwtProperties.getTimeExceptionBan());
        redisTemplate.opsForValue().set(BANNED_PREFIX + ip, "banned", banDuration);
        redisTemplate.delete(FAIL_COUNT_PREFIX + ip);
        log.warn("IP={} has been banned for {}ms due to repeated auth failures", ip, jwtProperties.getTimeExceptionBan());
    }
}
