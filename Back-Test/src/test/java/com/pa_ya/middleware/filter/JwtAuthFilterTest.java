package com.pa_ya.middleware.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pa_ya.middleware.metrics.JwtMetrics;
import com.pa_ya.middleware.service.IpBanService;
import com.pa_ya.middleware.service.JwtService;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.ServletOutputStream;
import java.io.OutputStream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link JwtAuthFilter} covering all branching paths (RNF-07).
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock private JwtService            jwtService;
    @Mock private JwtMetrics            jwtMetrics;
    @Mock private IpBanService          ipBanService;
    @Mock private ObjectMapper          objectMapper;
    @Mock private HttpServletRequest    request;
    @Mock private HttpServletResponse   response;
    @Mock private FilterChain           filterChain;
    @Mock private Timer                 timer;

    @InjectMocks
    private JwtAuthFilter jwtAuthFilter;

    @BeforeEach
    void setUp() throws Exception {
        ReflectionTestUtils.setField(jwtAuthFilter, "targetUrl", "http://backend:9090");
        when(jwtMetrics.getValidationLatencyTimer()).thenReturn(timer);

        // Make the timer.record() delegate to the actual supplier result
        when(timer.record(any(java.util.concurrent.Callable.class))).thenAnswer(inv -> {
            java.util.concurrent.Callable<?> callable = inv.getArgument(0);
            return callable.call();
        });

        ServletOutputStream sos = new ServletOutputStream() {
            private final OutputStream os = new ByteArrayOutputStream();
            @Override public boolean isReady() { return true; }
            @Override public void setWriteListener(jakarta.servlet.WriteListener wl) {}
            @Override public void write(int b) {}
        };
        lenient().when(response.getOutputStream()).thenReturn(sos);
    }

    @Test
    @DisplayName("Exempt path /api/v1/mdl/auth/login passes through without validation")
    void exemptPath_login_passesThrough() throws Exception {
        when(request.getRequestURI()).thenReturn("/api/v1/mdl/auth/login");
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService);
    }

    @Test
    @DisplayName("Exempt path /actuator/health passes through without validation")
    void exemptPath_actuator_passesThrough() throws Exception {
        when(request.getRequestURI()).thenReturn("/actuator/health");
        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Banned IP receives 401 without further processing")
    void bannedIp_receives401() throws Exception {
        when(request.getRequestURI()).thenReturn("/api/data");
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("10.0.0.1");
        when(ipBanService.isBanned("10.0.0.1")).thenReturn(true);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(401);
        verifyNoInteractions(jwtService);
    }

    @Test
    @DisplayName("Missing Authorization header returns 401")
    void missingAuthHeader_returns401() throws Exception {
        when(request.getRequestURI()).thenReturn("/api/data");
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("10.0.0.2");
        when(ipBanService.isBanned("10.0.0.2")).thenReturn(false);
        when(request.getHeader("Authorization")).thenReturn(null);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(401);
        verify(ipBanService).recordFailure("10.0.0.2");
    }

    @Test
    @DisplayName("Invalid Bearer token returns 401")
    void invalidToken_returns401() throws Exception {
        when(request.getRequestURI()).thenReturn("/api/data");
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("10.0.0.3");
        when(ipBanService.isBanned("10.0.0.3")).thenReturn(false);
        when(request.getHeader("Authorization")).thenReturn("Bearer bad.token");
        when(jwtService.validateToken("bad.token")).thenReturn(false);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(401);
        verify(ipBanService).recordFailure("10.0.0.3");
    }

    @Test
    @DisplayName("Valid token triggers redirect to TARGET_URL")
    void validToken_redirectsToTarget() throws Exception {
        when(request.getRequestURI()).thenReturn("/api/data");
        when(request.getQueryString()).thenReturn("foo=bar");
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("10.0.0.4");
        when(ipBanService.isBanned("10.0.0.4")).thenReturn(false);
        when(request.getHeader("Authorization")).thenReturn("Bearer valid.token");
        when(jwtService.validateToken("valid.token")).thenReturn(true);
        when(jwtService.extractSubject("valid.token")).thenReturn("alice");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).sendRedirect("http://backend:9090/api/data?foo=bar");
        verify(ipBanService).resetFailures("10.0.0.4");
        verify(jwtMetrics).recordValidationSuccess();
    }

    @Test
    @DisplayName("X-Forwarded-For header is used as client IP")
    void xForwardedFor_usedAsClientIp() throws Exception {
        when(request.getRequestURI()).thenReturn("/api/data");
        when(request.getHeader("X-Forwarded-For")).thenReturn("192.168.1.1, 10.0.0.1");
        when(ipBanService.isBanned("192.168.1.1")).thenReturn(true);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(401);
    }
}
