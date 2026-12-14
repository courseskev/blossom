package com.blossom.config;

import com.blossom.model.Role;
import com.blossom.security.JwtAuthenticationFilter;
import com.blossom.security.RestAccessDeniedHandler;
import com.blossom.security.RestAuthenticationEntryPoint;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Configuracion de seguridad.
 *
 * La API es sin estado y se autentica con un token en la cabecera Authorization,
 * de modo que no hay sesion ni formulario de login que proteger: por eso se
 * desactivan CSRF, el login por formulario y la creacion de sesion.
 *
 * Reglas de acceso:
 *  - registro, login, catalogo y documentacion: publicos;
 *  - escritura del catalogo: solo ADMIN;
 *  - cualquier otro endpoint: autenticado.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_GET = {
            "/api/products",
            "/api/products/*",
            "/api/products/categories",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            // Por tipo seria ambiguo: mvcHandlerMappingIntrospector tambien implementa
            // CorsConfigurationSource. Se pide el bean por nombre.
            @Qualifier("corsConfigurationSource") CorsConfigurationSource corsSource,
            JwtAuthenticationFilter jwtFilter,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) throws Exception {

        return http
                .cors(cors -> cors.configurationSource(corsSource))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()
                        // El navegador manda el preflight sin la cabecera Authorization.
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/products").hasAuthority(Role.ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/products/*").hasAuthority(Role.ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/products/*").hasAuthority(Role.ADMIN)
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /** BCrypt para registrar y validar credenciales. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
