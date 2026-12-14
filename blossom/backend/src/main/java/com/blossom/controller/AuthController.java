package com.blossom.controller;

import com.blossom.dto.AuthResponse;
import com.blossom.dto.LoginRequest;
import com.blossom.dto.RegisterRequest;
import com.blossom.dto.UserResponse;
import com.blossom.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Registra la cuenta y devuelve ya el token, para no obligar a un login inmediato. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Permite al cliente recuperar la sesion a partir de un token guardado. */
    @GetMapping("/me")
    public UserResponse currentUser(@AuthenticationPrincipal String email) {
        return authService.findByEmail(email);
    }
}
