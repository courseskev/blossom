package com.blossom.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credenciales opcionales del administrador inicial. Se informan por entorno
 * (APP_ADMIN_EMAIL / APP_ADMIN_PASSWORD) y nunca se guardan en el repositorio.
 */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String email, String password) {

    public boolean isConfigured() {
        return email != null && !email.isBlank()
                && password != null && !password.isBlank();
    }
}
