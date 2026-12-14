package com.blossom.repository;

import com.blossom.model.Product;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

/**
 * Filtros de busqueda componibles (nombre, categoria, rango de precio).
 *
 * Cada filtro es una Specification independiente y nula cuando su criterio no
 * viene informado, de modo que Specification.allOf(...) los combina sin necesidad
 * de un metodo de repositorio por cada combinacion posible (que serian 2^4).
 */
public final class ProductSpecification {

    private ProductSpecification() {
    }

    /** Coincidencia parcial e insensible a mayusculas; se apoya en idx_products_name sobre lower(name). */
    public static Specification<Product> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern);
    }

    /** Coincidencia exacta pero insensible a mayusculas: "Books" y "books" son la misma categoria. */
    public static Specification<Product> hasCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        return (root, query, cb) -> cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase());
    }

    public static Specification<Product> priceGreaterThanOrEqual(BigDecimal minPrice) {
        if (minPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<Product> priceLessThanOrEqual(BigDecimal maxPrice) {
        if (maxPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }

    /**
     * Combina los filtros informados. Sin ninguno devuelve una Specification vacia,
     * que para Spring Data equivale a "sin where": listar todo.
     */
    public static Specification<Product> search(String name, String category,
                                                BigDecimal minPrice, BigDecimal maxPrice) {
        return Specification.allOf(
                nameContains(name),
                hasCategory(category),
                priceGreaterThanOrEqual(minPrice),
                priceLessThanOrEqual(maxPrice));
    }
}
