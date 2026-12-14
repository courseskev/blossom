package com.blossom.model;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.persistence.EntityListeners;

import java.time.Instant;
import java.util.Objects;

/**
 * Herencia de reutilizacion: aporta identificador, auditoria y bloqueo optimista
 * a todas las entidades sin crear una tabla propia.
 *
 * @MappedSuperclass NO es polimorfica: no se puede consultar "todos los BaseEntity",
 * ni declarar una asociacion cuyo tipo sea BaseEntity. Sus columnas simplemente se
 * copian en la tabla de cada subclase. Contrasta con la herencia de Order, que si
 * es polimorfica en base de datos (ver Order).
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Bloqueo optimista: dos escrituras concurrentes sobre la misma fila -> OptimisticLockException. */
    @Version
    @Column(nullable = false)
    private Long version;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    /**
     * Igualdad por id. Mientras la entidad es transitoria (id nulo) solo es igual a
     * si misma, para no romper los Set que la contengan antes de persistirla.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BaseEntity that)) {
            return false;
        }
        return id != null && Objects.equals(id, that.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
