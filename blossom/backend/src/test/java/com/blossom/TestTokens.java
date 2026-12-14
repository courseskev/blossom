package com.blossom;

import com.blossom.model.Role;
import com.blossom.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/** Emite tokens validos para los tests de integracion que necesitan autenticarse. */
@Component
public class TestTokens {

    @Autowired
    private JwtService jwtService;

    public String bearerFor(String email, String... roles) {
        return "Bearer " + jwtService.generateToken(email, List.of(roles));
    }

    public String admin() {
        return bearerFor("admin@blossom.test", Role.ADMIN, Role.USER);
    }

    public String user() {
        return bearerFor("user@blossom.test", Role.USER);
    }
}
