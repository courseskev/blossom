package com.blossom.service;

import com.blossom.dto.LoginRequest;
import com.blossom.dto.RegisterRequest;
import com.blossom.dto.UserResponse;
import com.blossom.exception.BusinessRuleException;
import com.blossom.exception.InvalidCredentialsException;
import com.blossom.exception.ResourceNotFoundException;
import com.blossom.model.Role;
import com.blossom.model.User;
import com.blossom.repository.RoleRepository;
import com.blossom.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registra un usuario con el rol basico. La contrasena se guarda siempre
     * cifrada con BCrypt; el texto plano no llega nunca a la entidad.
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Ya existe una cuenta con el email " + email);
        }

        Role defaultRole = roleRepository.findByName(Role.USER)
                .orElseThrow(() -> new IllegalStateException(
                        "El rol " + Role.USER + " no esta en la base de datos"));

        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName().trim());
        user.addRole(defaultRole);

        return UserResponse.from(userRepository.save(user));
    }

    /**
     * Valida las credenciales y devuelve el usuario.
     *
     * Email desconocido y contrasena incorrecta producen la misma excepcion, para
     * no revelar cuales de los dos fallo.
     */
    public User authenticate(LoginRequest request) {
        User user = userRepository.findByEmail(normalize(request.email()))
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return user;
    }

    public UserResponse findByEmail(String email) {
        return userRepository.findByEmail(normalize(email))
                .map(UserResponse::from)
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", email));
    }

    /**
     * El email es un identificador, no texto libre: se guarda y se busca siempre
     * en minusculas para que "Ada@x.com" y "ada@x.com" sean la misma cuenta.
     */
    private String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
