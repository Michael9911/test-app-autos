package com.pa_ya.middleware.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pa_ya.middleware.dto.ErrorResponse;
import com.pa_ya.middleware.metrics.JwtMetrics;
import com.pa_ya.middleware.service.IpBanService;
import com.pa_ya.middleware.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servlet filter that intercepts every incoming request (RF-01) and either:
 * <ol>
 *   <li>Passes exempt paths ({@code /api/v1/mdl/auth/**}, {@code /actuator/**}) straight through.</li>
 *   <li>Extracts and validates the JWT from the {@code Authorization: Bearer} header (RF-02, RF-03).</li>
 *   <li>On valid token → issues an HTTP 302 redirect to {@code TARGET_URL + original path + query} (RF-04).</li>
 *   <li>On invalid/absent token → responds with a structured 401 JSON body (RF-05) and records the
 *       failure for IP-ban tracking (RF-13).</li>
 * </ol>
 *
 * <p>Validation latency is recorded via Micrometer (RF-10, RNF-02).</p>
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final List<String> EXEMPT_PREFIXES = Arrays.asList(
            "/api/v1/mdl/auth/",
            "/actuator/",
            "/actuator",
            "/swagger-ui/",
            "/swagger-ui.html",
            "/v3/api-docs",
            "/v3/api-docs/"
    );

    private final JwtService    jwtService;
    private final JwtMetrics    jwtMetrics;
    private final IpBanService  ipBanService;
    private final ObjectMapper  objectMapper;


    /**
     * Core filter logic.
     *
     * @param request     the incoming HTTP request
     * @param response    the HTTP response
     * @param filterChain the remaining filter chain
     * @throws ServletException on servlet errors
     * @throws IOException      on I/O errors
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();

        // RF-01: pass exempt paths through without validation
        if (isExempt(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = resolveClientIp(request);

        // RF-13: reject banned IPs immediately (using IpBanService)
        if (isIpBannedByService(clientIp)) {
            log.warn("Request from banned IP={} rejected", clientIp);
            writeUnauthorized(response, request, "IP temporarily banned due to repeated failures");
            return;
        }


        // RF-02: extract token from Authorization header
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            recordFailureAndRespond(response, request, clientIp, "Missing or malformed Authorization header");
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        // RF-03: validate token with latency recording (RF-10)
        boolean valid = jwtMetrics.getValidationLatencyTimer().record(() -> jwtService.validateToken(token));

        if (!Boolean.TRUE.equals(valid)) {
            recordFailureAndRespond(response, request, clientIp, "Invalid or expired JWT token");
            return;
        }

        // Token is valid → reset failure counter and create authentication context
        jwtMetrics.recordValidationSuccess();
        ipBanService.resetFailures(clientIp);

        Long userId = jwtService.extractUserId(token);
        List<String> roles = jwtService.extractRoles(token);
        List<GrantedAuthority> authorities = roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toList());

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userId, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        log.debug("After setAuthentication, context: {}", SecurityContextHolder.getContext().getAuthentication());

        filterChain.doFilter(request, response);
    }

    /**
     * Safely calls {@link IpBanService#isBanned(String)} with a fallback that returns
     * {@code false} when Redis is unreachable. This prevents Redis outages from
     * blocking all traffic.
     */
    private boolean isIpBannedByService(String ip) {
        try {
            return ipBanService.isBanned(ip);
        } catch (Exception e) {
            log.warn("Redis unavailable while checking banned status for IP={}, assuming not banned", ip);
            return false;
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Determines whether a path is exempt from JWT validation.
     *
     * @param path the request URI
     * @return {@code true} if the path is exempt
     */
    private boolean isExempt(String path) {
        return EXEMPT_PREFIXES.stream().anyMatch(path::startsWith);
    }

    /**
     * Records a validation failure, increments the IP failure counter, and writes a 401 response.
     *
     * @param response the HTTP response
     * @param request  the HTTP request (for path metadata)
     * @param ip       the client IP
     * @param message  the error message
     * @throws IOException on write failure
     */
    private void recordFailureAndRespond(
            HttpServletResponse response,
            HttpServletRequest request,
            String ip,
            String message) throws IOException {

        jwtMetrics.recordValidationFailure();
        ipBanService.recordFailure(ip);
        writeUnauthorized(response, request, message);
    }

    /**
     * Writes a structured 401 JSON error body (RF-05).
     *
     * @param response the HTTP response
     * @param request  the HTTP request
     * @param message  human-readable error detail
     * @throws IOException on serialization failure
     */
    private void writeUnauthorized(
            HttpServletResponse response,
            HttpServletRequest request,
            String message) throws IOException {

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorResponse body = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.UNAUTHORIZED.value())
                .error("Unauthorized")
                .message(message)
                .path(request.getRequestURI())
                .build();
        objectMapper.writeValue(response.getOutputStream(), body);
    }

    /**
     * Resolves the real client IP, honouring the {@code X-Forwarded-For} proxy header.
     *
     * @param request the HTTP request
     * @return the resolved IP address string
     */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
