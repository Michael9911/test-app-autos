package com.pa_ya.middleware.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Respuesta estándar de la API, unificada para todos los endpoints.
 * @param <T> Tipo de dato contenido en el campo 'data'.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    /** Indica si la operación fue exitosa. */
    private boolean success;

    /** Mensaje descriptivo (opcional). */
    private String message;

    /** Datos de la respuesta (puede ser null). */
    private T data;

    /** Código HTTP de la respuesta. */
    private int status;

    /** Marca de tiempo UTC del momento de la respuesta. */
    private Instant timestamp;
}