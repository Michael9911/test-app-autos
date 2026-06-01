package com.pa_ya.middleware.service;

import com.pa_ya.middleware.config.JwtProperties;
import com.pa_ya.middleware.entity.UserEntity;
import com.pa_ya.middleware.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AuthService} covering login, refresh, and revoke flows (RNF-07).
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository    userRepository;
    @Mock private PasswordEncoder   passwordEncoder;
    @Mock private JwtService        jwtService;
    @Mock private TokenStoreService tokenStoreService;
    @Mock private JwtProperties     jwtProperties;

    @InjectMocks
    private AuthService authService;

    private UserEntity testUser;

    @BeforeEach
    void setUp() {
        testUser = UserEntity.builder()
                .id(1L)
                .username("alice")
                .password("$2a$10$hashedPassword")
                .roles("ROLE_USER")
                .enabled(true)
                .build();
    }

    // -------------------------------------------------------------------------
    // login()
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("login() returns token pair on valid credentials")
    void login_validCredentials_returnsTokenPair() {
        when(userRepository.findByUsernameAndEnabledTrue("alice")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("secret", testUser.getPassword())).thenReturn(true);
        when(jwtService.generateAccessToken(eq("alice"), anyList())).thenReturn("access-token");
        when(jwtService.generateRefreshToken(eq("alice"), anyList())).thenReturn("refresh-token");
        when(jwtProperties.getRtExpirationMs()).thenReturn(604_800_000L);

        AuthService.TokenPair pair = authService.login("alice", "secret");

        assertThat(pair.accessToken()).isEqualTo("access-token");
        assertThat(pair.refreshToken()).isEqualTo("refresh-token");
        verify(tokenStoreService).saveRefreshToken(eq(1L), eq("refresh-token"), any(Duration.class));
        verify(tokenStoreService).cacheUserRoles(eq("alice"), eq("ROLE_USER"), any(Duration.class));
    }

    @Test
    @DisplayName("login() throws AuthException when user not found")
    void login_userNotFound_throwsAuthException() {
        when(userRepository.findByUsernameAndEnabledTrue("alice")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.login("alice", "secret"))
                .isInstanceOf(AuthService.AuthException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    @DisplayName("login() throws AuthException on password mismatch")
    void login_wrongPassword_throwsAuthException() {
        when(userRepository.findByUsernameAndEnabledTrue("alice")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrong", testUser.getPassword())).thenReturn(false);
        assertThatThrownBy(() -> authService.login("alice", "wrong"))
                .isInstanceOf(AuthService.AuthException.class)
                .hasMessage("Invalid credentials");
    }

    // -------------------------------------------------------------------------
    // refresh()
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("refresh() rotates tokens when refresh token is valid and not revoked")
    void refresh_validToken_rotatesTokens() {
        when(jwtService.validateToken("old-refresh")).thenReturn(true);
        when(tokenStoreService.isTokenRevoked("old-refresh")).thenReturn(false);
        when(jwtService.extractSubject("old-refresh")).thenReturn("alice");
        when(jwtService.extractRoles("old-refresh")).thenReturn(List.of("ROLE_USER"));
        when(jwtService.extractExpiration("old-refresh"))
                .thenReturn(new Date(System.currentTimeMillis() + 100_000));
        when(userRepository.findByUsernameAndEnabledTrue("alice")).thenReturn(Optional.of(testUser));
        when(jwtService.generateAccessToken(eq("alice"), anyList())).thenReturn("new-access");
        when(jwtService.generateRefreshToken(eq("alice"), anyList())).thenReturn("new-refresh");
        when(jwtProperties.getRtExpirationMs()).thenReturn(604_800_000L);

        AuthService.TokenPair pair = authService.refresh("old-refresh");

        assertThat(pair.accessToken()).isEqualTo("new-access");
        assertThat(pair.refreshToken()).isEqualTo("new-refresh");
        verify(tokenStoreService).revokeToken(eq("old-refresh"), any(Duration.class));
        verify(tokenStoreService).deleteRefreshToken(1L);
        verify(tokenStoreService).saveRefreshToken(eq(1L), eq("new-refresh"), any(Duration.class));
    }

    @Test
    @DisplayName("refresh() throws AuthException when token is invalid")
    void refresh_invalidToken_throwsAuthException() {
        when(jwtService.validateToken("bad-token")).thenReturn(false);
        assertThatThrownBy(() -> authService.refresh("bad-token"))
                .isInstanceOf(AuthService.AuthException.class)
                .hasMessageContaining("Invalid or expired");
    }

    @Test
    @DisplayName("refresh() throws AuthException when token is revoked")
    void refresh_revokedToken_throwsAuthException() {
        when(jwtService.validateToken("rev-token")).thenReturn(true);
        when(tokenStoreService.isTokenRevoked("rev-token")).thenReturn(true);
        assertThatThrownBy(() -> authService.refresh("rev-token"))
                .isInstanceOf(AuthService.AuthException.class)
                .hasMessageContaining("revoked");
    }

    // -------------------------------------------------------------------------
    // revoke()
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("revoke() successfully revokes a valid, stored refresh token")
    void revoke_validToken_revokes() {
        when(jwtService.validateToken("rt")).thenReturn(true);
        when(jwtService.extractSubject("rt")).thenReturn("alice");
        when(userRepository.findByUsernameAndEnabledTrue("alice")).thenReturn(Optional.of(testUser));
        when(tokenStoreService.getRefreshToken(1L)).thenReturn(Optional.of("rt"));
        when(jwtService.extractExpiration("rt"))
                .thenReturn(new Date(System.currentTimeMillis() + 100_000));

        assertThatNoException().isThrownBy(() -> authService.revoke("rt"));

        verify(tokenStoreService).revokeToken(eq("rt"), any(Duration.class));
        verify(tokenStoreService).deleteRefreshToken(1L);
    }

    @Test
    @DisplayName("revoke() throws AuthException when refresh token not in Redis")
    void revoke_tokenNotInRedis_throwsAuthException() {
        when(jwtService.validateToken("rt")).thenReturn(true);
        when(jwtService.extractSubject("rt")).thenReturn("alice");
        when(userRepository.findByUsernameAndEnabledTrue("alice")).thenReturn(Optional.of(testUser));
        when(tokenStoreService.getRefreshToken(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.revoke("rt"))
                .isInstanceOf(AuthService.AuthException.class)
                .hasMessageContaining("not found");
    }
}
