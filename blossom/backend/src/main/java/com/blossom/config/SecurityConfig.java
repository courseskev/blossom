package com.blossom.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuracion de seguridad.
 *
 * La API es sin estado y se autentica con token, de modo que no hay sesion ni
 * formulario de login que proteger: por eso se desactivan CSRF y el login por
 * formulario que Spring Security habilita por defecto.
 *
 * TODO: las reglas de autorizacion por endpoint (lectura publica del catalogo,
 * escritura reservada a ADMIN) se anaden junto con el filtro JWT.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            // Por tipo seria ambiguo: mvcHandlerMappingIntrospector tambien implementa
            // CorsConfigurationSource. Se pide el bean por nombre.
            @Qualifier("corsConfigurationSource") CorsConfigurationSource corsSource)
            throws Exception {
        return http
                .cors(cors -> cors.configurationSource(corsSource))
                // Sin estado y con token: no hay sesion ni formulario que proteger con CSRF.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }

    /** BCrypt para registrar y validar credenciales. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
