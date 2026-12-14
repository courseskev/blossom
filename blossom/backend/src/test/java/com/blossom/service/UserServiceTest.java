package com.blossom.service;

import com.blossom.dto.LoginRequest;
import com.blossom.dto.RegisterRequest;
import com.blossom.dto.UserResponse;
import com.blossom.exception.BusinessRuleException;
import com.blossom.exception.InvalidCredentialsException;
import com.blossom.model.Role;
import com.blossom.model.User;
import com.blossom.repository.RoleRepository;
import com.blossom.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    /** Encoder real: lo que se quiere comprobar es que la contrasena acaba cifrada. */
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private UserService service() {
        return new UserService(userRepository, roleRepository, passwordEncoder);
    }

    private void givenDefaultRoleExists() {
        when(roleRepository.findByName(Role.USER)).thenReturn(Optional.of(new Role(Role.USER)));
    }

    private void echoSavedUser() {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
    }

    // --- registro ---

    @Test
    void registerStoresThePasswordHashedAndNeverInPlainText() {
        when(userRepository.existsByEmail("ada@blossom.test")).thenReturn(false);
        givenDefaultRoleExists();
        echoSavedUser();

        service().register(new RegisterRequest("ada@blossom.test", "secret123", "Ada Lovelace"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        String stored = captor.getValue().getPasswordHash();

        assertThat(stored).isNotEqualTo("secret123");
        assertThat(stored).startsWith("$2a$");
        assertThat(passwordEncoder.matches("secret123", stored)).isTrue();
    }

    @Test
    void registerAssignsTheBasicRole() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        givenDefaultRoleExists();
        echoSavedUser();

        UserResponse created =
                service().register(new RegisterRequest("new@blossom.test", "secret123", "New User"));

        assertThat(created.roles()).containsExactly(Role.USER);
        assertThat(created.email()).isEqualTo("new@blossom.test");
        assertThat(created.fullName()).isEqualTo("New User");
    }

    @Test
    void registerRejectsADuplicateEmail() {
        when(userRepository.existsByEmail("taken@blossom.test")).thenReturn(true);

        assertThatThrownBy(() -> service()
                .register(new RegisterRequest("taken@blossom.test", "secret123", "Taken")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("taken@blossom.test");

        verify(userRepository, never()).save(any());
    }

    @Test
    void registerNormalizesTheEmailSoCaseDoesNotCreateDuplicates() {
        when(userRepository.existsByEmail("ada@blossom.test")).thenReturn(false);
        givenDefaultRoleExists();
        echoSavedUser();

        UserResponse created = service()
                .register(new RegisterRequest("  Ada@Blossom.TEST  ", "secret123", "Ada"));

        // Se consulta y se guarda en minusculas, no con lo que escribio el usuario.
        verify(userRepository).existsByEmail("ada@blossom.test");
        assertThat(created.email()).isEqualTo("ada@blossom.test");
    }

    @Test
    void registerTrimsTheFullName() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        givenDefaultRoleExists();
        echoSavedUser();

        UserResponse created = service()
                .register(new RegisterRequest("x@blossom.test", "secret123", "  Ada Lovelace  "));

        assertThat(created.fullName()).isEqualTo("Ada Lovelace");
    }

    @Test
    void registerFailsLoudlyIfTheBasicRoleIsMissing() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(roleRepository.findByName(Role.USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service()
                .register(new RegisterRequest("x@blossom.test", "secret123", "X")))
                .isInstanceOf(IllegalStateException.class);
    }

    // --- autenticacion ---

    @Test
    void authenticateAcceptsTheCorrectPassword() {
        User stored = new User("ada@blossom.test", passwordEncoder.encode("secret123"), "Ada");
        when(userRepository.findByEmail("ada@blossom.test")).thenReturn(Optional.of(stored));

        User authenticated = service().authenticate(new LoginRequest("ada@blossom.test", "secret123"));

        assertThat(authenticated.getEmail()).isEqualTo("ada@blossom.test");
    }

    @Test
    void authenticateRejectsAWrongPassword() {
        User stored = new User("ada@blossom.test", passwordEncoder.encode("secret123"), "Ada");
        when(userRepository.findByEmail("ada@blossom.test")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service()
                .authenticate(new LoginRequest("ada@blossom.test", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void authenticateRejectsAnUnknownEmailWithTheSameErrorAsAWrongPassword() {
        when(userRepository.findByEmail("ghost@blossom.test")).thenReturn(Optional.empty());

        // Mismo tipo y mismo mensaje que el caso anterior: no se puede deducir
        // si el email existe.
        assertThatThrownBy(() -> service()
                .authenticate(new LoginRequest("ghost@blossom.test", "secret123")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Credenciales invalidas");
    }

    @Test
    void authenticateNormalizesTheEmailToo() {
        User stored = new User("ada@blossom.test", passwordEncoder.encode("secret123"), "Ada");
        when(userRepository.findByEmail("ada@blossom.test")).thenReturn(Optional.of(stored));

        assertThat(service().authenticate(new LoginRequest("ADA@Blossom.test", "secret123")))
                .isNotNull();
    }
}
