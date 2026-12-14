package com.blossom.config;

import com.blossom.model.Role;
import com.blossom.model.User;
import com.blossom.repository.RoleRepository;
import com.blossom.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

/**
 * Crea la cuenta de administrador a partir de variables de entorno.
 *
 * Las credenciales no se siembran en una migracion porque el repositorio es
 * publico y quedarian en el historial. Quien necesite un administrador arranca
 * la aplicacion con APP_ADMIN_EMAIL y APP_ADMIN_PASSWORD; si no se informan, la
 * aplicacion funciona igual y todas las cuentas se crean por el registro, con el
 * rol basico.
 *
 * Es idempotente: si la cuenta ya existe no se toca, de modo que reiniciar la
 * aplicacion no reescribe una contrasena cambiada a mano.
 */
@Configuration
public class AdminBootstrap {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final int MIN_PASSWORD_LENGTH = 8;

    @Bean
    public ApplicationRunner createAdminIfConfigured(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AdminProperties properties) {

        return args -> {
            if (!properties.isConfigured()) {
                log.info("No se ha configurado APP_ADMIN_EMAIL/APP_ADMIN_PASSWORD: "
                        + "no se crea ninguna cuenta de administrador");
                return;
            }

            String email = properties.email().trim().toLowerCase(Locale.ROOT);

            if (properties.password().length() < MIN_PASSWORD_LENGTH) {
                throw new IllegalStateException(
                        "APP_ADMIN_PASSWORD debe tener al menos " + MIN_PASSWORD_LENGTH + " caracteres");
            }

            if (userRepository.existsByEmail(email)) {
                log.info("La cuenta de administrador {} ya existe; no se modifica", email);
                return;
            }

            Role adminRole = roleRepository.findByName(Role.ADMIN)
                    .orElseThrow(() -> new IllegalStateException("Falta el rol " + Role.ADMIN));
            Role userRole = roleRepository.findByName(Role.USER)
                    .orElseThrow(() -> new IllegalStateException("Falta el rol " + Role.USER));

            User admin = new User(email, passwordEncoder.encode(properties.password()), "Administrador");
            admin.addRole(adminRole);
            admin.addRole(userRole);
            userRepository.save(admin);

            log.info("Cuenta de administrador creada para {}", email);
        };
    }
}
