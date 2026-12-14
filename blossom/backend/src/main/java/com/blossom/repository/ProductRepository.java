package com.blossom.repository;

import com.blossom.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Spring Data implementa esta interfaz en tiempo de arranque: el patron Repository
 * se declara, no se escribe.
 *
 * JpaSpecificationExecutor añade los metodos que aceptan Specification, que es lo
 * que permite componer los filtros de busqueda sin un metodo por combinacion.
 */
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
}
