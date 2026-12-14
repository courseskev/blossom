package com.blossom.config;

import com.blossom.AbstractIntegrationTest;
import com.blossom.model.Role;
import com.blossom.model.User;
import com.blossom.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/** Con app.admin.* informados, la cuenta de administrador se crea al arrancar. */
@TestPropertySource(properties = {
        "app.admin.email=boot-admin@blossom.test",
        "app.admin.password=bootstrap1234"
})
class AdminBootstrapIT extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void createsTheAdminAccountWithBothRoles() {
        User admin = userRepository.findByEmail("boot-admin@blossom.test").orElseThrow();

        assertThat(admin.getRoles()).extracting(Role::getName)
                .containsExactlyInAnyOrder(Role.ADMIN, Role.USER);
    }

    @Test
    void storesTheAdminPasswordHashed() {
        User admin = userRepository.findByEmail("boot-admin@blossom.test").orElseThrow();

        assertThat(admin.getPasswordHash()).isNotEqualTo("bootstrap1234");
        assertThat(passwordEncoder.matches("bootstrap1234", admin.getPasswordHash())).isTrue();
    }
}
