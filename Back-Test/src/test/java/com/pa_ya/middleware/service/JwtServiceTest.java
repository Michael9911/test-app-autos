package com.pa_ya.middleware.service;

import com.pa_ya.middleware.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.*;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link JwtService} covering RS256 token generation and validation (RNF-07).
 */
@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    @Mock
    private JwtProperties jwtProperties;

    @InjectMocks
    private JwtService jwtService;

    private String privatePem;
    private String publicPem;

    @BeforeEach
    void setUp() throws Exception {
        // Generate a fresh RSA key pair for each test
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();

        privatePem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(kp.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----";

        publicPem = "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(kp.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----";

        when(jwtProperties.getPrivateKey()).thenReturn(privatePem);
        when(jwtProperties.getPublicKey()).thenReturn(publicPem);
        when(jwtProperties.getExpirationMs()).thenReturn(3_600_000L);
        when(jwtProperties.getRtExpirationMs()).thenReturn(604_800_000L);

        jwtService.initKeys();
    }

    @Test
    @DisplayName("generateAccessToken returns a non-blank JWT")
    void generateAccessToken_returnsToken() {
        String token = jwtService.generateAccessToken("user1", List.of("ROLE_USER"));
        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3); // header.payload.signature
    }

    @Test
    @DisplayName("generateRefreshToken returns a non-blank JWT")
    void generateRefreshToken_returnsToken() {
        String token = jwtService.generateRefreshToken("user1", List.of("ROLE_USER"));
        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("validateToken returns true for a valid access token")
    void validateToken_validToken_returnsTrue() {
        String token = jwtService.generateAccessToken("user1", List.of("ROLE_USER"));
        assertThat(jwtService.validateToken(token)).isTrue();
    }

    @Test
    @DisplayName("validateToken returns false for a tampered token")
    void validateToken_tamperedToken_returnsFalse() {
        String token = jwtService.generateAccessToken("user1", List.of("ROLE_USER"));
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";
        assertThat(jwtService.validateToken(tampered)).isFalse();
    }

    @Test
    @DisplayName("validateToken returns false for a blank token")
    void validateToken_blankToken_returnsFalse() {
        assertThat(jwtService.validateToken("")).isFalse();
    }

    @Test
    @DisplayName("extractSubject returns correct username")
    void extractSubject_returnsCorrectUsername() {
        String token = jwtService.generateAccessToken("alice", List.of("ROLE_USER"));
        assertThat(jwtService.extractSubject(token)).isEqualTo("alice");
    }

    @Test
    @DisplayName("extractRoles returns correct roles list")
    void extractRoles_returnsCorrectRoles() {
        List<String> roles = List.of("ROLE_USER", "ROLE_ADMIN");
        String token = jwtService.generateAccessToken("alice", roles);
        assertThat(jwtService.extractRoles(token)).containsExactlyInAnyOrderElementsOf(roles);
    }

    @Test
    @DisplayName("extractExpiration returns a future date for access token")
    void extractExpiration_returnsFutureDate() {
        String token = jwtService.generateAccessToken("alice", List.of("ROLE_USER"));
        assertThat(jwtService.extractExpiration(token).getTime())
                .isGreaterThan(System.currentTimeMillis());
    }

    @Test
    @DisplayName("initKeys throws IllegalStateException on invalid PEM")
    void initKeys_invalidPem_throwsIllegalStateException() {
        when(jwtProperties.getPrivateKey()).thenReturn("INVALID_PEM");
        assertThatThrownBy(() -> jwtService.initKeys())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to load RSA keys");
    }
}
