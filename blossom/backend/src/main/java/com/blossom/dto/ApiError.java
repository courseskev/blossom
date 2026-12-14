package com.blossom.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Forma unica de error de la API. Que todos los fallos tengan la misma estructura
 * es lo que permite al frontend tratarlos en un solo sitio
 *
 * fieldErrors solo viaja en los 400 de validacion; en el resto es null y Jackson
 * lo omite.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, null);
    }

    public static ApiError validation(String message, String path, Map<String, String> fieldErrors) {
        return new ApiError(Instant.now(), 400, "Bad Request", message, path, fieldErrors);
    }
}
