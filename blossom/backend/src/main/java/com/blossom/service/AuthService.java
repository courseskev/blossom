package com.blossom.service;

import com.blossom.dto.AuthResponse;
import com.blossom.dto.LoginRequest;
import com.blossom.dto.RegisterRequest;
import com.blossom.dto.UserResponse;
import com.blossom.model.User;
import com.blossom.security.JwtService;
import org.springframework.stereotype.Service;

/**
 * Orquesta registro y login: delega las credenciales en UserService y emite el
 * token. Se mantiene aparte para que UserService no dependa de la seguridad.
 */
@Service
public class AuthService {

    private final UserService userService;
    private final JwtService jwtService;

    public AuthService(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        return withToken(userService.register(request));
    }

    public AuthResponse login(LoginRequest request) {
        User user = userService.authenticate(request);
        return withToken(UserResponse.from(user));
    }

    public UserResponse findByEmail(String email) {
        return userService.findByEmail(email);
    }

    private AuthResponse withToken(UserResponse user) {
        String token = jwtService.generateToken(user.email(), user.roles());
        return AuthResponse.of(token, jwtService.getExpiration().toSeconds(), user);
    }
}
