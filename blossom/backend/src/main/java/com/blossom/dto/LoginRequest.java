package com.blossom.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * El login no valida formato ni longitud mas alla de que los campos vengan.
 *
 * Exigir aqui las mismas reglas que en el registro devolveria un 400 distinguible
 * para una contrasena "mal formada", lo que ayuda a enumerar credenciales. Unas
 * credenciales que no sirven son siempre un 401, sin matices.
 */
public record LoginRequest(

        @NotBlank(message = "El email es obligatorio")
        String email,

        @NotBlank(message = "La contrasena es obligatoria")
        String password) {
}
