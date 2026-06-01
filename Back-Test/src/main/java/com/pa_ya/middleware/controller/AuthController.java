package com.pa_ya.middleware.controller;

import com.pa_ya.middleware.config.JwtProperties;
import com.pa_ya.middleware.dto.AuthResponse;
import com.pa_ya.middleware.dto.ErrorResponse;
import com.pa_ya.middleware.dto.LoginRequest;
import com.pa_ya.middleware.metrics.JwtMetrics;
import com.pa_ya.middleware.service.AuthService;
import com.pa_ya.middleware.service.AuthService.AuthException;
import com.pa_ya.middleware.service.AuthService.TokenPair;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

/**
 * REST controller exposing the authentication endpoints (RF-06, RF-17, RF-19):
 * <ul>
 *   <li>{@code POST /api/v1/mdl/auth/login}   — authenticate and issue tokens</li>
 *   <li>{@code POST /api/v1/mdl/auth/refresh}  — rotate refresh token</li>
 *   <li>{@code POST /api/v1/mdl/auth/revoke}   — revoke refresh token (logout)</li>
 * </ul>
 *
 * <p>Access token is returned both in the response body and in the
 * {@code Authorization} header (RF-18). Refresh token is set as an
 * {@code HttpOnly, SameSite=Strict, Secure} cookie (RF-18, RF-23, RNF-12).</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/mdl/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Endpoints para autenticación de usuarios")
public class AuthController {

    private static final String REFRESH_TOKEN_COOKIE = "refreshToken";

    private final AuthService   authService;
    private final JwtMetrics    jwtMetrics;
    private final JwtProperties jwtProperties;

    // -------------------------------------------------------------------------
    // POST /api/v1/mdl/auth/login
    // -------------------------------------------------------------------------

    /**
     * Authenticates the user and issues access + refresh tokens (RF-06).
     *
     * @param loginRequest the request body with username and password
     * @param response     the HTTP response (for setting cookie and header)
     * @return 200 with {@link AuthResponse} body, or 401 on failure
     */
    @Operation(summary = "Iniciar sesión", description = "Autentica al usuario y devuelve un token JWT")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Éxito", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletResponse response) {
        log.info("Inicio del controlador {}", response.getHeaderNames());
        try {
            TokenPair tokens = authService.login(loginRequest.getUsername(), loginRequest.getPassword());
            jwtMetrics.recordLoginSuccess();
            return buildTokenResponse(tokens, response);
        } catch (AuthException ex) {
            jwtMetrics.recordLoginFailure();
            log.warn("Login failed for username={}: {}", loginRequest.getUsername(), ex.getMessage());
            return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Unauthorized", ex.getMessage(), "/api/v1/mdl/auth/login");
        }
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/mdl/auth/refresh
    // -------------------------------------------------------------------------

    /**
     * Rotates the refresh token (RF-17, RF-21).
     *
     * <p>The current refresh token is extracted from the {@code refreshToken} cookie,
     * validated, revoked, and replaced with new tokens.</p>
     *
     * @param request  the HTTP request (for reading the cookie)
     * @param response the HTTP response (for setting the new cookie and header)
     * @return 200 with new {@link AuthResponse}, or 401 on failure
     */
    @Operation(summary = "Refrescar token", description = "Refresca el token de actualización")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Éxito", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "401", description = "Token de actualización inválido o expirado"),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(HttpServletRequest request, HttpServletResponse response) {
        Optional<String> refreshTokenOpt = extractRefreshCookie(request);

        if (refreshTokenOpt.isEmpty()) {
            jwtMetrics.recordRefreshFailure();
            return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Unauthorized",
                    "Missing refresh token cookie", "/api/v1/mdl/auth/refresh");
        }

        try {
            TokenPair tokens = authService.refresh(refreshTokenOpt.get());
            jwtMetrics.recordRefreshSuccess();
            return buildTokenResponse(tokens, response);
        } catch (AuthException ex) {
            jwtMetrics.recordRefreshFailure();
            log.warn("Failed refresh token attempt: {}", ex.getMessage());
            return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Unauthorized",
                    ex.getMessage(), "/api/v1/mdl/auth/refresh");
        }
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/mdl/auth/revoke
    // -------------------------------------------------------------------------

    /**
     * Revokes the refresh token and clears the cookie (RF-19).
     *
     * @param request  the HTTP request (for reading the cookie)
     * @param response the HTTP response (for expiring the cookie)
     * @return 200 on success, 400 if token is absent or already revoked
     */
    @Operation(summary = "Revocar token", description = "Revoca el token de actualización")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Éxito", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "400", description = "Token de actualización no presente o ya revocado"),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    @PostMapping("/revoke")
    public ResponseEntity<?> revoke(HttpServletRequest request, HttpServletResponse response) {
        Optional<String> refreshTokenOpt = extractRefreshCookie(request);

        if (refreshTokenOpt.isEmpty()) {
            return buildErrorResponse(HttpStatus.BAD_REQUEST, "Bad Request",
                    "No refresh token cookie present", "/api/v1/mdl/auth/revoke");
        }

        try {
            authService.revoke(refreshTokenOpt.get());
            clearRefreshCookie(response);
            log.info("Refresh token revoked successfully (logout)");
            return ResponseEntity.ok().body("{\"message\":\"Logout successful\"}");
        } catch (AuthException ex) {
            return buildErrorResponse(HttpStatus.BAD_REQUEST, "Bad Request",
                    ex.getMessage(), "/api/v1/mdl/auth/revoke");
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Builds the 200 response with access token in body + header,
     * and refresh token as an HttpOnly cookie (RF-18, RF-23, RNF-12).
     *
     * @param tokens   the new token pair
     * @param response the HTTP response
     * @return the {@link ResponseEntity}
     */
    private ResponseEntity<AuthResponse> buildTokenResponse(TokenPair tokens, HttpServletResponse response) {
        // Access token in Authorization header (RFC 6750)
        response.setHeader(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.accessToken());

        // Refresh token as HttpOnly, SameSite=Strict, Secure cookie (RF-23, RNF-12)
        Cookie cookie = new Cookie(REFRESH_TOKEN_COOKIE, tokens.refreshToken());
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/v1/mdl/auth/");
        cookie.setMaxAge((int) (jwtProperties.getRtExpirationMs() / 1000));
        // SameSite=Strict must be set via header (Servlet API < 6 doesn't expose it directly)
        response.addCookie(cookie);
        response.setHeader("Set-Cookie",
                REFRESH_TOKEN_COOKIE + "=" + tokens.refreshToken()
                        + "; Path=/api/v1/mdl/auth/; HttpOnly; Secure; SameSite=Strict; Max-Age="
                        + (jwtProperties.getRtExpirationMs() / 1000));

        AuthResponse body = AuthResponse.builder()
                .accessToken(tokens.accessToken())
                .tokenType("Bearer")
                .expiresIn(jwtProperties.getExpirationMs())
                .build();

        return ResponseEntity.ok(body);
    }

    /**
     * Extracts the {@code refreshToken} value from the request cookies.
     *
     * @param request the HTTP request
     * @return an {@link Optional} containing the token value, or empty
     */
    private Optional<String> extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return Optional.empty();
        return Arrays.stream(cookies)
                .filter(c -> REFRESH_TOKEN_COOKIE.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }

    /**
     * Clears the refresh token cookie by setting its max age to 0.
     *
     * @param response the HTTP response
     */
    private void clearRefreshCookie(HttpServletResponse response) {
        response.setHeader("Set-Cookie",
                REFRESH_TOKEN_COOKIE + "=; Path=/api/v1/mdl/auth/; HttpOnly; Secure; SameSite=Strict; Max-Age=0");
    }

    /**
     * Builds a structured error {@link ResponseEntity}.
     *
     * @param status  the HTTP status
     * @param error   the error label
     * @param message the human-readable message
     * @param path    the request path
     * @return the error response entity
     */
    private ResponseEntity<ErrorResponse> buildErrorResponse(
            HttpStatus status, String error, String message, String path) {

        ErrorResponse body = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(error)
                .message(message)
                .path(path)
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
