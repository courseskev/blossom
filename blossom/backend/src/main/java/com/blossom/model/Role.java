package com.blossom.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * El rol es dato, no tipo: se modela como tabla y no como subclase de User.
 *
 * Razon: el discriminador de JPA es inmutable una vez persistida la fila, y un
 * usuario puede cambiar de rol o tener varios a la vez. Una jerarquia de herencia
 * no admite ninguna de las dos cosas.
 */
@Entity
@Table(name = "roles")
public class Role extends BaseEntity {

    public static final String USER = "ROLE_USER";
    public static final String ADMIN = "ROLE_ADMIN";

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    protected Role() {
        // requerido por JPA
    }

    public Role(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
