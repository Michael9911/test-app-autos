package com.pa_ya.middleware.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Binds JWT-related properties from {@code application.yml} (prefix {@code jwt}).
 *
 * <p>Values may be encrypted with Jasypt and will be decrypted automatically.</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /**
     * Access token lifetime in milliseconds.
     * Defaults to 3 600 000 ms (1 hour).
     */
    private long expirationMs = 3_600_000L;

    /**
     * Refresh token lifetime in milliseconds.
     * Defaults to 604 800 000 ms (7 days).
     */
    private long rtExpirationMs = 604_800_000L;

    /**
     * Duration in milliseconds to ban an IP after 3 consecutive 401 responses.
     */
    private long timeExceptionBan = 300_000L;

    /**
     * PEM-encoded RSA private key (PKCS#8) used to sign tokens (RS256).
     * Load from environment variable {@code JWT_PRIVATE_KEY}.
     */
    private String privateKey;

    /**
     * PEM-encoded RSA public key used to verify tokens (RS256).
     * Load from environment variable {@code JWT_PUBLIC_KEY}.
     */
    private String publicKey;
}
