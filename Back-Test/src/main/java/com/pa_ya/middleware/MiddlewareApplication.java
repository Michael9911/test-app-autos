package com.pa_ya.middleware;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Middleware application.
 *
 * <p>Centralizes JWT-based authentication, proxying validated requests
 * to the configured TARGET_URL, and exposes Prometheus metrics.</p>
 *
 * @author pa_ya
 * @version 1.0.0
 */
@SpringBootApplication
public class MiddlewareApplication {

    public static void main(String[] args) {
        SpringApplication.run(MiddlewareApplication.class, args);
    }
}
