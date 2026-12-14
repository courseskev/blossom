package com.blossom.service;

import com.blossom.dto.PageResponse;
import com.blossom.dto.ProductRequest;
import com.blossom.dto.ProductResponse;
import com.blossom.exception.ResourceNotFoundException;
import com.blossom.model.Product;
import com.blossom.repository.ProductRepository;
import com.blossom.repository.ProductSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public PageResponse<ProductResponse> search(String name, String category,
                                                BigDecimal minPrice, BigDecimal maxPrice,
                                                Pageable pageable) {
        Page<Product> page = productRepository.findAll(
                ProductSpecification.search(name, category, minPrice, maxPrice), pageable);
        return PageResponse.of(page, ProductResponse::from);
    }

    public ProductResponse findById(Long id) {
        return ProductResponse.from(getOrThrow(id));
    }

    /** Alimenta el desplegable de categorias del frontend sin hardcodearlas. */
    public List<String> findCategories() {
        return productRepository.findAll().stream()
                .map(Product::getCategory)
                .distinct()
                .sorted()
                .toList();
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product(
                request.name(),
                request.description(),
                request.category(),
                request.price(),
                request.stock());
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getOrThrow(id);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setStock(request.stock());
        // Entidad gestionada: el flush de la transaccion persiste los cambios.
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        productRepository.delete(getOrThrow(id));
    }

    /** Un unico sitio donde "no existe" se convierte en 404. */
    private Product getOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Producto", id));
    }
}
