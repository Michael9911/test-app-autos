package com.pa_ya.middleware.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Structured JSON error response body returned on authentication failures.
 *
 * <p>Follows RFC 7807 spirit: includes timestamp, HTTP status, error label and message.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {

    /** UTC timestamp of the error. */
    private Instant timestamp;

    /** HTTP status code (e.g., 401, 403). */
    private int status;

    /** Short error label (e.g., "Unauthorized"). */
    private String error;

    /** Human-readable description of the problem. */
    private String message;

    /** Request path that triggered the error. */
    private String path;
}
