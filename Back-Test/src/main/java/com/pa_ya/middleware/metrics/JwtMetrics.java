package com.pa_ya.middleware.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Centralizes Micrometer metric registration and recording for JWT operations (RF-10).
 *
 * <p>Exposes the following metrics at {@code /actuator/prometheus}:
 * <ul>
 *   <li>{@code jwt_validation_success_total} — valid tokens processed</li>
 *   <li>{@code jwt_validation_failure_total} — invalid/absent tokens rejected</li>
 *   <li>{@code jwt_validation_latency_seconds} — validation latency histogram</li>
 *   <li>{@code jwt_login_total} — login attempts (labeled success/failure)</li>
 *   <li>{@code jwt_refresh_total} — refresh attempts (labeled success/failure)</li>
 * </ul>
 * </p>
 */
@Slf4j
@Component
public class JwtMetrics {

    private final Counter validationSuccessCounter;
    private final Counter validationFailureCounter;
    private final Counter loginSuccessCounter;
    private final Counter loginFailureCounter;
    private final Counter refreshSuccessCounter;
    private final Counter refreshFailureCounter;
    private final Timer   validationLatencyTimer;

    /**
     * Registers all metrics with the provided {@link MeterRegistry}.
     *
     * @param registry the Micrometer meter registry (auto-wired by Spring)
     */
    public JwtMetrics(MeterRegistry registry) {
        this.validationSuccessCounter = Counter.builder("jwt_validation_success_total")
                .description("Number of successfully validated JWT tokens")
                .register(registry);

        this.validationFailureCounter = Counter.builder("jwt_validation_failure_total")
                .description("Number of rejected JWT tokens (invalid, absent or expired)")
                .register(registry);

        this.loginSuccessCounter = Counter.builder("jwt_login_total")
                .tag("result", "success")
                .description("Successful login attempts")
                .register(registry);

        this.loginFailureCounter = Counter.builder("jwt_login_total")
                .tag("result", "failure")
                .description("Failed login attempts")
                .register(registry);

        this.refreshSuccessCounter = Counter.builder("jwt_refresh_total")
                .tag("result", "success")
                .description("Successful refresh token rotations")
                .register(registry);

        this.refreshFailureCounter = Counter.builder("jwt_refresh_total")
                .tag("result", "failure")
                .description("Failed refresh token attempts")
                .register(registry);

        this.validationLatencyTimer = Timer.builder("jwt_validation_latency_seconds")
                .description("Time taken to validate a JWT token (target p99 < 50ms)")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);
    }

    /** Increments the successful JWT validation counter. */
    public void recordValidationSuccess() {
        validationSuccessCounter.increment();
    }

    /** Increments the failed JWT validation counter. */
    public void recordValidationFailure() {
        validationFailureCounter.increment();
    }

    /** Increments the successful login counter. */
    public void recordLoginSuccess() {
        loginSuccessCounter.increment();
    }

    /** Increments the failed login counter. */
    public void recordLoginFailure() {
        loginFailureCounter.increment();
    }

    /** Increments the successful refresh counter. */
    public void recordRefreshSuccess() {
        refreshSuccessCounter.increment();
    }

    /** Increments the failed refresh counter. */
    public void recordRefreshFailure() {
        refreshFailureCounter.increment();
    }

    /**
     * Exposes the validation latency {@link Timer} for wrapping validation code.
     *
     * @return the {@link Timer} instance
     */
    public Timer getValidationLatencyTimer() {
        return validationLatencyTimer;
    }
}
