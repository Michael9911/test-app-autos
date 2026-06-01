package com.pa_ya.middleware.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pa_ya.middleware.dto.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Filter that validates the {@code Origin} header on state-changing requests to prevent
 * CSRF attacks (RF-22, RNF-13).
 *
 * <p>Only applies to mutable HTTP methods: POST, PUT, PATCH, DELETE.
 * The allowed origins are supplied via the {@code CORS_ALLOWED_ORIGINS} environment variable.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class CsrfOriginFilter extends OncePerRequestFilter {

    private static final Set<String> MUTABLE_METHODS = Set.of(
            HttpMethod.POST.name(),
            HttpMethod.PUT.name(),
            HttpMethod.PATCH.name(),
            HttpMethod.DELETE.name()
    );

    @Value("${cors.allowed-origins}")
    private String allowedOriginsRaw;

    private final ObjectMapper objectMapper;

    /**
     * Validates the Origin header for mutable requests.
     *
     * @param request     the HTTP request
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

        if (!MUTABLE_METHODS.contains(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String origin = request.getHeader("Origin");
        List<String> allowed = Arrays.asList(allowedOriginsRaw.split(","));

        if (origin != null && !allowed.contains(origin.trim())) {
            log.warn("CSRF origin check failed: Origin='{}' not in allowed list", origin);
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ErrorResponse body = ErrorResponse.builder()
                    .timestamp(Instant.now())
                    .status(HttpStatus.FORBIDDEN.value())
                    .error("Forbidden")
                    .message("Origin not allowed")
                    .path(request.getRequestURI())
                    .build();
            objectMapper.writeValue(response.getOutputStream(), body);
            return;
        }
        filterChain.doFilter(request, response);
    }
}
