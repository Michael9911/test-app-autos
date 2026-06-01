package com.pa_ya.middleware.service;

import com.pa_ya.middleware.config.JwtProperties;
import io.jsonwebtoken.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.List;

/**
 * Service responsible for generating and validating JWTs using the RS256 algorithm (RF-16).
 *
 * <p>Keys are loaded once at startup via {@link PostConstruct}. All generated tokens include
 * the claims {@code sub}, {@code roles}, {@code iat} and {@code exp} (RF-08).</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties jwtProperties;

    private PrivateKey privateKey;
    private PublicKey publicKey;

    /**
     * Loads RSA keys from PEM-encoded environment variables at startup.
     * Strips PEM headers and decodes Base64.
     *
     * @throws IllegalStateException if the keys cannot be parsed
     */
    @PostConstruct
    public void initKeys() {
        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");

            // Load private key (PKCS#8)
            String privateKeyPem = jwtProperties.getPrivateKey()
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s+", "");
            byte[] privateBytes = Base64.getDecoder().decode(privateKeyPem);
            privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(privateBytes));

            // Load public key (X.509)
            String publicKeyPem = jwtProperties.getPublicKey()
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s+", "");
            byte[] publicBytes = Base64.getDecoder().decode(publicKeyPem);
            publicKey = kf.generatePublic(new X509EncodedKeySpec(publicBytes));

            log.info("RSA keys loaded successfully for JWT signing (RS256).");
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to load RSA keys for JWT", ex);
        }
    }

    /**
     * Generates a signed access token for the given subject and roles (RF-08, RF-16).
     *
     * @param subject the username (JWT {@code sub} claim)
     * @param roles   list of role strings (JWT {@code roles} claim)
     * @return signed JWT access token
     */
    public String generateAccessToken(String subject, List<String> roles) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(subject)
                .claim("roles", roles)
                .issuedAt(new Date(now))
                .expiration(new Date(now + jwtProperties.getExpirationMs()))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    /**
     * Generates a signed refresh token for the given subject (RF-14, RF-16).
     *
     * @param subject the username (JWT {@code sub} claim)
     * @param roles   list of role strings
     * @return signed JWT refresh token
     */
    public String generateRefreshToken(String subject, List<String> roles) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(subject)
                .claim("roles", roles)
                .claim("type", "refresh")
                .issuedAt(new Date(now))
                .expiration(new Date(now + jwtProperties.getRtExpirationMs()))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    /**
     * Validates a JWT token: signature, expiration and structure (RF-03).
     *
     * @param token the JWT string to validate
     * @return {@code true} if the token is valid, {@code false} otherwise
     */
    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (ExpiredJwtException ex) {
            log.warn("JWT token has expired");
        } catch (UnsupportedJwtException ex) {
            log.warn("Unsupported JWT token");
        } catch (MalformedJwtException ex) {
            log.warn("Malformed JWT token");
        } catch (SecurityException ex) {
            log.warn("Invalid JWT signature");
        } catch (IllegalArgumentException ex) {
            log.warn("JWT claims string is empty");
        }
        return false;
    }

    /**
     * Extracts the subject ({@code sub} claim) from a token without full validation.
     * Use only after {@link #validateToken(String)} returns {@code true}.
     *
     * @param token the JWT string
     * @return the subject string
     */
    public String extractSubject(String token) {
        return parseClaims(token).getPayload().getSubject();
    }

    /**
     * Extracts the expiration date from a token.
     *
     * @param token the JWT string
     * @return expiration {@link Date}
     */
    public Date extractExpiration(String token) {
        return parseClaims(token).getPayload().getExpiration();
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Parses and verifies the token against the RSA public key.
     *
     * @param token the JWT string
     * @return the parsed {@link Jws} containing claims
     */
    private Jws<Claims> parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token);
    }

    public Long extractUserId(String token) {
        // Obtén el subject del token (que debería ser el userId)
        Claims claims = Jwts.parser().verifyWith(publicKey).build().parseSignedClaims(token).getPayload();
        return Long.valueOf(claims.getSubject());
    }

    public List<String> extractRoles(String token) {
        Claims claims = Jwts.parser().verifyWith(publicKey).build().parseSignedClaims(token).getPayload();
        return claims.get("roles", List.class); // si el claim se llama "roles"
    }
}
