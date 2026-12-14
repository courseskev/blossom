package com.blossom.repository;

import com.blossom.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * El repositorio se declara sobre Order, la superclase abstracta: las consultas son
 * polimorficas y devuelven ShippedOrder y PickupOrder mezclados, cada uno con su
 * subtipo concreto. Esto es lo que @MappedSuperclass no permitiria hacer.
 *
 * El @EntityGraph evita el N+1 del historial: sin el, cada orden dispararia una
 * consulta extra por sus lineas y otra por el producto de cada linea.
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items", "items.product"})
    Page<Order> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findWithItemsById(Long id);
}
