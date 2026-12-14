package com.blossom.service;

import com.blossom.dto.PageResponse;
import com.blossom.dto.ProductRequest;
import com.blossom.dto.ProductResponse;
import com.blossom.exception.ResourceNotFoundException;
import com.blossom.model.Product;
import com.blossom.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unitarios del servicio: el repositorio esta mockeado, asi que lo que se prueba
 * es la logica del servicio y no el acceso a datos, que se cubre en los tests
 * de repositorio.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product product(Long id, String name, String category, String price, int stock) {
        Product product = new Product(name, "desc", category, new BigDecimal(price), stock);
        product.setId(id);
        return product;
    }

    private ProductRequest request(String name, String category, String price, int stock) {
        return new ProductRequest(name, "desc", category, new BigDecimal(price), stock);
    }

    // --- lectura ---

    @Test
    void findByIdReturnsTheMappedProduct() {
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product(1L, "Clean Code", "books", "40.00", 5)));

        ProductResponse found = productService.findById(1L);

        assertThat(found.id()).isEqualTo(1L);
        assertThat(found.name()).isEqualTo("Clean Code");
        assertThat(found.price()).isEqualByComparingTo("40.00");
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void searchMapsThePageKeepingItsMetadata() {
        Page<Product> page = new PageImpl<>(
                List.of(product(1L, "Clean Code", "books", "40.00", 5)),
                PageRequest.of(0, 12),
                1);
        when(productRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(page);

        PageResponse<ProductResponse> result =
                productService.search("clean", "books", null, null, PageRequest.of(0, 12));

        assertThat(result.content()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.page()).isZero();
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isTrue();
    }

    @Test
    void categoriesAreDistinctAndSorted() {
        when(productRepository.findAll()).thenReturn(List.of(
                product(1L, "A", "electronics", "10.00", 1),
                product(2L, "B", "books", "10.00", 1),
                product(3L, "C", "books", "10.00", 1)));

        assertThat(productService.findCategories()).containsExactly("books", "electronics");
    }

    // --- escritura ---

    @Test
    void createPersistsTheRequestedValues() {
        when(productRepository.save(any(Product.class))).thenAnswer(call -> {
            Product toSave = call.getArgument(0);
            toSave.setId(7L);
            return toSave;
        });

        ProductResponse created = productService.create(request("Nuevo", "books", "19.99", 3));

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Nuevo");
        assertThat(captor.getValue().getPrice()).isEqualByComparingTo("19.99");
        assertThat(captor.getValue().getStock()).isEqualTo(3);
        assertThat(created.id()).isEqualTo(7L);
    }

    @Test
    void updateMutatesTheManagedEntityWithoutCallingSave() {
        Product existing = product(1L, "Viejo", "books", "10.00", 1);
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));

        ProductResponse updated = productService.update(1L, request("Nuevo", "electronics", "25.50", 8));

        assertThat(updated.name()).isEqualTo("Nuevo");
        assertThat(updated.category()).isEqualTo("electronics");
        assertThat(updated.price()).isEqualByComparingTo("25.50");
        // La entidad esta gestionada: el flush de la transaccion basta, save() seria redundante.
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateThrowsNotFoundWhenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L, request("X", "books", "1.00", 1)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void deleteRemovesTheExistingProduct() {
        Product existing = product(1L, "Borrable", "books", "10.00", 1);
        when(productRepository.findById(1L)).thenReturn(Optional.of(existing));

        productService.delete(1L);

        verify(productRepository).delete(existing);
    }

    @Test
    void deleteThrowsNotFoundWhenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        // El tipo es necesario: ProductRepository hereda delete(Product) de
        // CrudRepository y delete(Specification) de JpaSpecificationExecutor.
        verify(productRepository, never()).delete(any(Product.class));
    }
}
