package com.blossom.controller;

import com.blossom.AbstractIntegrationTest;
import com.blossom.TestTokens;
import com.blossom.model.Product;
import com.blossom.model.Role;
import com.blossom.model.User;
import com.blossom.repository.OrderRepository;
import com.blossom.repository.ProductRepository;
import com.blossom.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Creacion de ordenes e historial. Los dos canales de entrega viajan por el
 * mismo endpoint, distinguidos por deliveryType.
 */
@AutoConfigureMockMvc
@Import(TestTokens.class)
class OrderControllerIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TestTokens tokens;

    private Long productId;
    private String buyer;
    private String other;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(new User("buyer@blossom.test", passwordEncoder.encode("secret123"), "Buyer"));
        userRepository.save(new User("other@blossom.test", passwordEncoder.encode("secret123"), "Other"));
        buyer = tokens.bearerFor("buyer@blossom.test", Role.USER);
        other = tokens.bearerFor("other@blossom.test", Role.USER);

        productId = productRepository
                .save(new Product("Teclado", "d", "electronics", new BigDecimal("20.00"), 10))
                .getId();
    }

    private String shippedBody(int quantity) {
        return """
                {"deliveryType":"SHIPPED","shippingAddress":"Calle 1","items":[{"productId":%d,"quantity":%d}]}
                """.formatted(productId, quantity);
    }

    private String pickupBody(int quantity) {
        return """
                {"deliveryType":"PICKUP","pickupLocation":"Tienda Centro","items":[{"productId":%d,"quantity":%d}]}
                """.formatted(productId, quantity);
    }

    // --- creacion ---

    @Test
    void createsAShippedOrderAddingTheShippingCost() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(shippedBody(2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveryType").value("SHIPPED"))
                .andExpect(jsonPath("$.shippingAddress").value("Calle 1"))
                .andExpect(jsonPath("$.pickupLocation").doesNotExist())
                .andExpect(jsonPath("$.itemsSubtotal").value(40.00))
                // 2 x 20.00 + 5.00 de envio
                .andExpect(jsonPath("$.total").value(45.00))
                .andExpect(jsonPath("$.items[0].unitPrice").value(20.00))
                .andExpect(jsonPath("$.items[0].subtotal").value(40.00));
    }

    @Test
    void createsAPickupOrderWithoutShippingCost() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(pickupBody(2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveryType").value("PICKUP"))
                .andExpect(jsonPath("$.pickupLocation").value("Tienda Centro"))
                .andExpect(jsonPath("$.shippingAddress").doesNotExist())
                .andExpect(jsonPath("$.total").value(40.00));
    }

    @Test
    void discountsStock() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(shippedBody(3)))
                .andExpect(status().isCreated());

        assertThat(productRepository.findById(productId).orElseThrow().getStock()).isEqualTo(7);
    }

    @Test
    void freezesThePriceSoLaterChangesDoNotAlterHistory() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(pickupBody(1)))
                .andExpect(status().isCreated());

        Product product = productRepository.findById(productId).orElseThrow();
        product.setPrice(new BigDecimal("99.00"));
        productRepository.saveAndFlush(product);

        mockMvc.perform(get("/api/orders").header("Authorization", buyer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].items[0].unitPrice").value(20.00))
                .andExpect(jsonPath("$.content[0].total").value(20.00));
    }

    @Test
    void rejectsInsufficientStockWith409AndKeepsStockIntact() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(shippedBody(50)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertThat(productRepository.findById(productId).orElseThrow().getStock()).isEqualTo(10);
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void rejectsAnUnknownProductWith404() throws Exception {
        String body = """
                {"deliveryType":"PICKUP","pickupLocation":"Tienda","items":[{"productId":999999,"quantity":1}]}
                """;

        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
    }

    // --- validacion del discriminador ---

    @Test
    void rejectsAnUnknownDeliveryTypeWith400() throws Exception {
        String body = """
                {"deliveryType":"TELEPORT","items":[{"productId":%d,"quantity":1}]}
                """.formatted(productId);

        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAShippedOrderWithoutAddress() throws Exception {
        String body = """
                {"deliveryType":"SHIPPED","items":[{"productId":%d,"quantity":1}]}
                """.formatted(productId);

        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.shippingAddress").exists());
    }

    @Test
    void rejectsAPickupOrderWithoutLocation() throws Exception {
        String body = """
                {"deliveryType":"PICKUP","items":[{"productId":%d,"quantity":1}]}
                """.formatted(productId);

        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.pickupLocation").exists());
    }

    @Test
    void rejectsAnEmptyOrder() throws Exception {
        String body = """
                {"deliveryType":"PICKUP","pickupLocation":"Tienda","items":[]}
                """;

        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.items").exists());
    }

    @Test
    void rejectsANonPositiveQuantity() throws Exception {
        String body = """
                {"deliveryType":"PICKUP","pickupLocation":"Tienda","items":[{"productId":%d,"quantity":0}]}
                """.formatted(productId);

        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    // --- historial ---

    @Test
    void historyReturnsBothDeliveryTypesWithTheirOwnPayload() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                .contentType(MediaType.APPLICATION_JSON).content(shippedBody(1)));
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                .contentType(MediaType.APPLICATION_JSON).content(pickupBody(1)));

        mockMvc.perform(get("/api/orders").header("Authorization", buyer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[?(@.deliveryType=='SHIPPED')].shippingAddress")
                        .value("Calle 1"))
                .andExpect(jsonPath("$.content[?(@.deliveryType=='PICKUP')].pickupLocation")
                        .value("Tienda Centro"));
    }

    @Test
    void historyOnlyShowsOwnOrders() throws Exception {
        mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                .contentType(MediaType.APPLICATION_JSON).content(pickupBody(1)));

        mockMvc.perform(get("/api/orders").header("Authorization", other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void anotherUserCannotReadSomeoneElsesOrder() throws Exception {
        String created = mockMvc.perform(post("/api/orders").header("Authorization", buyer)
                        .contentType(MediaType.APPLICATION_JSON).content(pickupBody(1)))
                .andReturn().getResponse().getContentAsString();
        long orderId = com.jayway.jsonpath.JsonPath.parse(created).read("$.id", Integer.class);

        mockMvc.perform(get("/api/orders/{id}", orderId).header("Authorization", other))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/orders/{id}", orderId).header("Authorization", buyer))
                .andExpect(status().isOk());
    }

    @Test
    void ordersRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON).content(pickupBody(1)))
                .andExpect(status().isUnauthorized());
    }
}
