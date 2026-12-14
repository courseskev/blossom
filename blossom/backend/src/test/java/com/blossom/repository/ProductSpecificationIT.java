package com.blossom.repository;

import com.blossom.AbstractDataJpaTest;
import com.blossom.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Busqueda de productos: cada filtro aislado, los tres combinados, casos borde
 * y paginacion. Contra Postgres real, porque es el SQL generado lo que se prueba.
 */
class ProductSpecificationIT extends AbstractDataJpaTest {

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        productRepository.saveAll(List.of(
                new Product("Clean Code", "desc", "books", new BigDecimal("40.00"), 5),
                new Product("Clean Architecture", "desc", "books", new BigDecimal("55.00"), 3),
                new Product("Refactoring", "desc", "books", new BigDecimal("70.00"), 2),
                new Product("Mechanical Keyboard", "desc", "electronics", new BigDecimal("120.00"), 8),
                new Product("Cleaning Kit", "desc", "accessories", new BigDecimal("15.00"), 20)));
        productRepository.flush();
    }

    private List<String> namesOf(List<Product> products) {
        return products.stream().map(Product::getName).toList();
    }

    private List<Product> search(String name, String category, String min, String max) {
        return productRepository.findAll(ProductSpecification.search(
                name,
                category,
                min == null ? null : new BigDecimal(min),
                max == null ? null : new BigDecimal(max)));
    }

    // --- filtros aislados ---

    @Test
    void filtersByPartialNameIgnoringCase() {
        List<Product> found = search("clean", null, null, null);

        // coincidencia parcial en cualquier posicion, sin importar mayusculas
        assertThat(namesOf(found))
                .containsExactlyInAnyOrder("Clean Code", "Clean Architecture", "Cleaning Kit");
    }

    @Test
    void filtersByCategoryIgnoringCase() {
        assertThat(namesOf(search(null, "books", null, null)))
                .containsExactlyInAnyOrder("Clean Code", "Clean Architecture", "Refactoring");

        // la categoria es exacta, pero no distingue mayusculas
        assertThat(namesOf(search(null, "BOOKS", null, null))).hasSize(3);
        assertThat(search(null, "book", null, null)).isEmpty();
    }

    @Test
    void filtersByPriceRangeInclusiveOnBothEnds() {
        List<Product> found = search(null, null, "40.00", "70.00");

        assertThat(namesOf(found))
                .containsExactlyInAnyOrder("Clean Code", "Clean Architecture", "Refactoring");
    }

    // --- combinaciones ---

    @Test
    void combinesNameCategoryAndPriceRange() {
        // "clean" deja 3; categoria books quita el kit de limpieza; el maximo de 50 quita Clean Architecture
        List<Product> found = search("clean", "books", "10.00", "50.00");

        assertThat(namesOf(found)).containsExactly("Clean Code");
    }

    @Test
    void combinationWithNoMatchesReturnsEmpty() {
        assertThat(search("clean", "electronics", null, null)).isEmpty();
    }

    // --- casos borde ---

    @Test
    void noFiltersReturnsEverything() {
        assertThat(search(null, null, null, null)).hasSize(5);
    }

    @Test
    void blankFiltersAreIgnoredJustLikeNulls() {
        // Un campo vacio en el formulario no debe filtrar nada.
        assertThat(search("", "   ", null, null)).hasSize(5);
    }

    @Test
    void onlyMinPriceIsAnOpenEndedRange() {
        assertThat(namesOf(search(null, null, "70.00", null)))
                .containsExactlyInAnyOrder("Refactoring", "Mechanical Keyboard");
    }

    @Test
    void onlyMaxPriceIsAnOpenEndedRange() {
        assertThat(namesOf(search(null, null, null, "40.00")))
                .containsExactlyInAnyOrder("Clean Code", "Cleaning Kit");
    }

    @Test
    void invertedRangeReturnsEmptyInsteadOfFailing() {
        assertThat(search(null, null, "100.00", "20.00")).isEmpty();
    }

    @Test
    void noResultsWhenNameMatchesNothing() {
        assertThat(search("zzz", null, null, null)).isEmpty();
    }

    // --- paginacion y orden ---

    @Test
    void paginatesFilteredResults() {
        Page<Product> firstPage = productRepository.findAll(
                ProductSpecification.search(null, "books", null, null),
                PageRequest.of(0, 2, Sort.by("price").ascending()));

        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(namesOf(firstPage.getContent())).containsExactly("Clean Code", "Clean Architecture");

        Page<Product> secondPage = productRepository.findAll(
                ProductSpecification.search(null, "books", null, null),
                PageRequest.of(1, 2, Sort.by("price").ascending()));

        assertThat(namesOf(secondPage.getContent())).containsExactly("Refactoring");
        assertThat(secondPage.isLast()).isTrue();
    }

    @Test
    void pageBeyondTheLastOneIsEmptyButKeepsTheTotal() {
        Page<Product> page = productRepository.findAll(
                ProductSpecification.search(null, null, null, null),
                PageRequest.of(10, 2));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(5);
    }
}
