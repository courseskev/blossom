package com.blossom.security;

import com.blossom.AbstractIntegrationTest;
import com.blossom.TestTokens;
import com.blossom.model.Product;
import com.blossom.repository.OrderRepository;
import com.blossom.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reglas de acceso: que es publico, que exige token y que exige ser ADMIN.
 *
 * La distincion importante es 401 frente a 403: sin token la respuesta es "no se
 * quien eres", con token insuficiente es "se quien eres y no puedes".
 */
@AutoConfigureMockMvc
@Import(TestTokens.class)
class SecurityRulesIT extends AbstractIntegrationTest {

    private static final String BODY = """
            {"name":"Nuevo","description":"d","category":"books","price":10.00,"stock":1}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private TestTokens tokens;

    private Long productId;

    @BeforeEach
    void setUp() {
        // Las ordenes van primero: order_items referencia products.
        orderRepository.deleteAll();
        productRepository.deleteAll();
        productId = productRepository
                .save(new Product("Existente", "d", "books", new BigDecimal("10.00"), 5))
                .getId();
    }

    // --- lectura publica ---

    @Test
    void catalogIsReadableWithoutAToken() throws Exception {
        mockMvc.perform(get("/api/products")).andExpect(status().isOk());
        mockMvc.perform(get("/api/products/{id}", productId)).andExpect(status().isOk());
        mockMvc.perform(get("/api/products/categories")).andExpect(status().isOk());
    }

    @Test
    void anInvalidTokenStillAllowsReadingPublicEndpoints() throws Exception {
        // El filtro no rechaza: deja la peticion sin autenticar y el endpoint es publico.
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer basura"))
                .andExpect(status().isOk());
    }

    // --- escritura: sin token ---

    @Test
    void writingWithoutATokenIs401() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));

        mockMvc.perform(put("/api/products/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/products/{id}", productId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anExpiredOrForgedTokenIsTreatedAsNoTokenAtAll() throws Exception {
        String forged = "Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbkBibG9zc29tLnRlc3QifQ.firma-falsa";

        mockMvc.perform(post("/api/products")
                        .header("Authorization", forged)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    // --- escritura: token de USER ---

    @Test
    void writingAsPlainUserIs403() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", tokens.user())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));

        mockMvc.perform(put("/api/products/{id}", productId)
                        .header("Authorization", tokens.user())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/products/{id}", productId)
                        .header("Authorization", tokens.user()))
                .andExpect(status().isForbidden());
    }

    @Test
    void aUserCannotBecomeAdminByClaimingTheRoleInAForgedToken() throws Exception {
        // Token con ROLE_ADMIN pero firmado con otra clave: la firma manda.
        String foreign = "Bearer " + new JwtService(
                "clave-impostora-hs256-con-mas-de-32-caracteres", java.time.Duration.ofHours(1))
                .generateToken("user@blossom.test", java.util.List.of("ROLE_ADMIN"));

        mockMvc.perform(post("/api/products")
                        .header("Authorization", foreign)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    // --- escritura: token de ADMIN ---

    @Test
    void adminCanCreateUpdateAndDelete() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/products/{id}", productId)
                        .header("Authorization", tokens.admin())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/products/{id}", productId)
                        .header("Authorization", tokens.admin()))
                .andExpect(status().isNoContent());
    }

    // --- endpoints de sesion ---

    @Test
    void meRequiresAToken() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void authEndpointsAreOpen() throws Exception {
        // Sin cuerpo valido dan 400, no 401: lo que importa es que no exigen token.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void corsPreflightIsNotBlockedByAuthentication() throws Exception {
        // El navegador manda el preflight sin la cabecera Authorization; si
        // respondiera 401, ninguna escritura del frontend llegaria a enviarse.
        mockMvc.perform(options("/api/products")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk());
    }
}
