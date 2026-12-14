package com.blossom.controller;

import com.blossom.AbstractIntegrationTest;
import com.blossom.TestTokens;
import com.blossom.model.Role;
import com.blossom.model.User;
import com.blossom.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contrato HTTP del registro y el login. */
@AutoConfigureMockMvc
@Import(TestTokens.class)
class AuthControllerIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TestTokens tokens;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        userRepository.save(new User(
                "existing@blossom.test", passwordEncoder.encode("secret123"), "Existing User"));
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    private Map<String, Object> registerBody() {
        Map<String, Object> body = new HashMap<>();
        body.put("email", "new@blossom.test");
        body.put("password", "secret123");
        body.put("fullName", "New User");
        return body;
    }

    private Map<String, Object> loginBody(String email, String password) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);
        return body;
    }

    // --- registro ---

    @Test
    void registersANewUserAndReturns201() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(registerBody())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andExpect(jsonPath("$.user.id").exists())
                .andExpect(jsonPath("$.user.email").value("new@blossom.test"))
                .andExpect(jsonPath("$.user.fullName").value("New User"))
                .andExpect(jsonPath("$.user.roles[0]").value(Role.USER));
    }

    @Test
    void registrationResponseNeverExposesThePassword() throws Exception {
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(registerBody())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat(response).doesNotContain("secret123");
        assertThat(response).doesNotContain("password");
        assertThat(response).doesNotContain("$2a$");
    }

    @Test
    void storedPasswordIsHashed() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(registerBody())))
                .andExpect(status().isCreated());

        User saved = userRepository.findByEmail("new@blossom.test").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("secret123");
        assertThat(passwordEncoder.matches("secret123", saved.getPasswordHash())).isTrue();
    }

    @Test
    void rejectsADuplicateEmailWith409() throws Exception {
        Map<String, Object> body = registerBody();
        body.put("email", "existing@blossom.test");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void duplicateCheckIgnoresCase() throws Exception {
        Map<String, Object> body = registerBody();
        body.put("email", "EXISTING@blossom.test");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsAMalformedEmailWith400() throws Exception {
        Map<String, Object> body = registerBody();
        body.put("email", "no-es-un-email");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value("El email no tiene un formato valido"));
    }

    @Test
    void rejectsAShortPasswordWith400() throws Exception {
        Map<String, Object> body = registerBody();
        body.put("password", "short");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void rejectsMissingRegistrationFields() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    // --- login ---

    @Test
    void logsInWithValidCredentials() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(loginBody("existing@blossom.test", "secret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("existing@blossom.test"))
                .andExpect(jsonPath("$.user.fullName").value("Existing User"));
    }

    @Test
    void rejectsAWrongPasswordWith401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(loginBody("existing@blossom.test", "wrong-password"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Credenciales invalidas"));
    }

    @Test
    void unknownEmailIsIndistinguishableFromAWrongPassword() throws Exception {
        String unknownEmail = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(loginBody("ghost@blossom.test", "secret123"))))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String wrongPassword = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(loginBody("existing@blossom.test", "nope"))))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        // Las dos respuestas solo pueden diferir en el timestamp: nada permite
        // averiguar que emails estan registrados.
        assertThat(extractMessage(unknownEmail)).isEqualTo(extractMessage(wrongPassword));
    }

    private String extractMessage(String body) throws Exception {
        return objectMapper.readTree(body).get("message").asText();
    }

    @Test
    void loginIsCaseInsensitiveOnTheEmail() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(loginBody("Existing@BLOSSOM.test", "secret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("existing@blossom.test"));
    }

    @Test
    void rejectsMissingLoginFieldsWith400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void registeredUserCanLogInImmediately() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(registerBody())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(loginBody("new@blossom.test", "secret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.roles[0]").value(Role.USER));
    }

    // --- sesion actual ---

    @Test
    void meReturnsTheUserBehindTheToken() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", tokens.bearerFor("existing@blossom.test", Role.USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("existing@blossom.test"))
                .andExpect(jsonPath("$.fullName").value("Existing User"));
    }

    @Test
    void theTokenFromLoginWorksAgainstMe() throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(loginBody("existing@blossom.test", "secret123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(response).get("accessToken").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("existing@blossom.test"));
    }
}
