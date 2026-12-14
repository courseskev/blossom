package com.blossom.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentacion de la API.
 *
 * Declarar el esquema bearerAuth permite pegar el token en Swagger UI y probar
 * los endpoints protegidos desde el navegador, sin curl.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI blossomOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Blossom API")
                        .version("v1")
                        .description("""
                                API de comercio electronico: catalogo, autenticacion y ordenes.

                                Para probar los endpoints protegidos: registrese o inicie sesion
                                en /api/auth, copie el accessToken y pulse Authorize.
                                """))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token devuelto por /api/auth/login")));
    }
}
