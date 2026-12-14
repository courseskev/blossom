package com.blossom.repository;

import com.blossom.AbstractDataJpaTest;
import com.blossom.model.Role;
import com.blossom.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class UserRepositoryIT extends AbstractDataJpaTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void findsUserByEmail() {
        userRepository.save(new User("ada@blossom.test", "$2a$10$hash", "Ada"));

        assertThat(userRepository.findByEmail("ada@blossom.test"))
                .isPresent()
                .get()
                .extracting(User::getFullName)
                .isEqualTo("Ada");
    }

    @Test
    void returnsEmptyForUnknownEmail() {
        assertThat(userRepository.findByEmail("nadie@blossom.test")).isEmpty();
    }

    @Test
    void reportsWhetherEmailIsTaken() {
        userRepository.save(new User("taken@blossom.test", "$2a$10$hash", "Taken"));

        assertThat(userRepository.existsByEmail("taken@blossom.test")).isTrue();
        assertThat(userRepository.existsByEmail("free@blossom.test")).isFalse();
    }

    @Test
    void findsSeededRolesByName() {
        // Los dos roles los siembra V1__schema.sql.
        assertThat(roleRepository.findByName(Role.USER)).isPresent();
        assertThat(roleRepository.findByName(Role.ADMIN)).isPresent();
        assertThat(roleRepository.findByName("ROLE_GHOST")).isEmpty();
    }

    @Test
    void persistsUserWithItsRoles() {
        User user = new User("roled@blossom.test", "$2a$10$hash", "Roled");
        user.addRole(roleRepository.findByName(Role.USER).orElseThrow());
        user.addRole(roleRepository.findByName(Role.ADMIN).orElseThrow());
        userRepository.save(user);

        User reloaded = userRepository.findByEmail("roled@blossom.test").orElseThrow();

        // Dos roles a la vez: lo que una jerarquia de subclases no permitiria.
        assertThat(reloaded.getRoles()).extracting(Role::getName)
                .containsExactlyInAnyOrder(Role.USER, Role.ADMIN);
    }
}
