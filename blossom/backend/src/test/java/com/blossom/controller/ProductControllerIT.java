package com.blossom.controller;

import com.blossom.AbstractIntegrationTest;
import com.blossom.TestTokens;
import com.blossom.model.Product;
import com.blossom.repository.OrderRepository;
import com.blossom.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP del CRUD de productos con MockMvc: codigos de estado, forma del
 * JSON y validacion de @Valid.
 */
@AutoConfigureMockMvc
@Import(TestTokens.class)
class ProductControllerIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private TestTokens tokens;

    private Long cleanCodeId;

    @BeforeEach
    void setUp() {
        // Las ordenes van primero: order_items referencia products, y las clases de
        // test comparten el mismo contenedor de Postgres.
        orderRepository.deleteAll();
        productRepository.deleteAll();
        List<Product> saved = productRepository.saveAll(List.of(
                new Product("Clean Code", "desc", "books", new BigDecimal("40.00"), 5),
                new Product("Mechanical Keyboard", "desc", "electronics", new BigDecimal("120.00"), 8),
                new Product("Cleaning Kit", "desc", "accessories", new BigDecimal("15.00"), 20)));
        cleanCodeId = saved.get(0).getId();
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    private Map<String, Object> validBody() {
        return Map.of(
                "name", "Producto nuevo",
                "description", "una descripcion",
                "category", "books",
                "price", "29.99",
                "stock", 10);
    }

    // --- GET lista ---

    @Test
    void listsProductsInAPageWithStableShape() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].id").exists())
                .andExpect(jsonPath("$.content[0].name").exists())
                .andExpect(jsonPath("$.content[0].price").exists())
                .andExpect(jsonPath("$.content[0].stock").exists());
    }

    @Test
    void filtersByNameCategoryAndPriceFromQueryParams() throws Exception {
        mockMvc.perform(get("/api/products").param("name", "clean"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/products").param("category", "electronics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Mechanical Keyboard"));

        mockMvc.perform(get("/api/products")
                        .param("minPrice", "20.00")
                        .param("maxPrice", "50.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Clean Code"));
    }

    @Test
    void respectsPageAndSizeParameters() throws Exception {
        mockMvc.perform(get("/api/products").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.last").value(false));
    }

    @Test
    void rejectsAMalformedNumericQueryParamWith400() throws Exception {
        mockMvc.perform(get("/api/products").param("minPrice", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El parametro 'minPrice' no tiene un valor valido"));
    }

    @Test
    void listsDistinctCategories() throws Exception {
        mockMvc.perform(get("/api/products/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0]").value("accessories"));
    }

    // --- GET detalle ---

    @Test
    void returnsProductDetail() throws Exception {
        mockMvc.perform(get("/api/products/{id}", cleanCodeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cleanCodeId))
                .andExpect(jsonPath("$.name").value("Clean Code"))
                .andExpect(jsonPath("$.category").value("books"))
                .andExpect(jsonPath("$.price").value(40.00))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void returns404ForUnknownProduct() throws Exception {
        mockMvc.perform(get("/api/products/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/products/999999"));
    }

    // --- POST ---

    @Test
    void createsProductAndReturns201WithLocation() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validBody())))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Producto nuevo"))
                .andExpect(jsonPath("$.price").value(29.99));

        assertThat(productRepository.count()).isEqualTo(4);
    }

    @Test
    void rejectsBlankNameAndReportsTheField() throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(validBody());
        body.put("name", "  ");

        mockMvc.perform(post("/api/products")
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").value("El nombre es obligatorio"));
    }

    @Test
    void rejectsNonPositivePriceAndNegativeStock() throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(validBody());
        body.put("price", "0");
        body.put("stock", -1);

        mockMvc.perform(post("/api/products")
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").value("El precio debe ser mayor que cero"))
                .andExpect(jsonPath("$.fieldErrors.stock").value("El stock no puede ser negativo"));
    }

    @Test
    void rejectsMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.category").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.stock").exists());
    }

    @Test
    void rejectsMalformedJsonWith400() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El cuerpo de la peticion no es valido"));
    }

    // --- PUT ---

    @Test
    void updatesAnExistingProduct() throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(validBody());
        body.put("name", "Clean Code (2a ed.)");
        body.put("price", "45.00");

        mockMvc.perform(put("/api/products/{id}", cleanCodeId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cleanCodeId))
                .andExpect(jsonPath("$.name").value("Clean Code (2a ed.)"))
                .andExpect(jsonPath("$.price").value(45.00));

        assertThat(productRepository.findById(cleanCodeId).orElseThrow().getPrice())
                .isEqualByComparingTo("45.00");
    }

    @Test
    void returns404WhenUpdatingUnknownProduct() throws Exception {
        mockMvc.perform(put("/api/products/{id}", 999999)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validBody())))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesTheBodyOnUpdateToo() throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(validBody());
        body.put("category", "");

        mockMvc.perform(put("/api/products/{id}", cleanCodeId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.category").exists());
    }

    // --- DELETE ---

    @Test
    void deletesAnExistingProductAndReturns204() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", cleanCodeId)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isNoContent());

        assertThat(productRepository.existsById(cleanCodeId)).isFalse();
        assertThat(productRepository.count()).isEqualTo(2);
    }

    @Test
    void returns404WhenDeletingUnknownProduct() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", 999999)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isNotFound());
    }
}
