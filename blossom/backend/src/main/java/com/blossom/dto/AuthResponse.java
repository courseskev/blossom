package com.blossom.dto;

/**
 * Respuesta de login y registro: el token de acceso y el usuario al que
 * pertenece, para que el cliente no tenga que decodificar el token solo para
 * saber el nombre o los roles.
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserResponse user) {

    public static AuthResponse of(String accessToken, long expiresInSeconds, UserResponse user) {
        return new AuthResponse(accessToken, "Bearer", expiresInSeconds, user);
    }
}
