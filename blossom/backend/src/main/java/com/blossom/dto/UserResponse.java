package com.blossom.dto;

import com.blossom.model.Role;
import com.blossom.model.User;

import java.util.List;

/**
 * Vista publica del usuario. No incluye el hash de la contrasena: el DTO existe
 * justamente para que ese campo no pueda escaparse por serializar la entidad.
 */
public record UserResponse(
        Long id,
        String email,
        String fullName,
        List<String> roles) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRoles().stream().map(Role::getName).sorted().toList());
    }
}
