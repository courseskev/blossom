package com.blossom.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "clave-de-pruebas-hs256-con-mas-de-32-caracteres";
    private static final String OTHER_SECRET = "otra-clave-distinta-hs256-con-mas-de-32-chars";

    private JwtService service() {
        return new JwtService(SECRET, Duration.ofHours(1));
    }

    @Test
    void generatesARandomKeyWhenNoSecretIsConfigured() {
        // Sin clave configurada la aplicacion arranca igual, pero cada instancia
        // firma con una clave propia.
        JwtService first = new JwtService("", Duration.ofHours(1));
        JwtService second = new JwtService(null, Duration.ofHours(1));

        String token = first.generateToken("ada@blossom.test", List.of("ROLE_USER"));

        assertThat(first.parse(token)).isPresent();
        assertThat(second.parse(token)).isEmpty();
    }

    @Test
    void rejectsASecretTooShortForHs256() {
        assertThatThrownBy(() -> new JwtService("corta", Duration.ofHours(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    void generatedTokenCarriesSubjectAndRoles() {
        String token = service().generateToken("ada@blossom.test", List.of("ROLE_USER", "ROLE_ADMIN"));

        Claims claims = service().parse(token).orElseThrow();

        assertThat(claims.getSubject()).isEqualTo("ada@blossom.test");
        assertThat(JwtService.rolesOf(claims)).containsExactly("ROLE_USER", "ROLE_ADMIN");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void acceptsATokenSignedWithTheSameKey() {
        String token = service().generateToken("ada@blossom.test", List.of("ROLE_USER"));

        assertThat(service().parse(token)).isPresent();
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() {
        String foreign = new JwtService(OTHER_SECRET, Duration.ofHours(1))
                .generateToken("ada@blossom.test", List.of("ROLE_ADMIN"));

        assertThat(service().parse(foreign)).isEmpty();
    }

    @Test
    void rejectsATamperedToken() {
        String token = service().generateToken("ada@blossom.test", List.of("ROLE_USER"));

        // Alterar el payload invalida la firma: no se puede ascender a ADMIN
        // editando el token.
        String[] parts = token.split("\\.");
        String tampered = parts[0] + "." + parts[1].substring(0, parts[1].length() - 2) + "XX." + parts[2];

        assertThat(service().parse(tampered)).isEmpty();
    }

    @Test
    void rejectsAnExpiredToken() {
        // Vigencia negativa: nace caducado.
        JwtService expiring = new JwtService(SECRET, Duration.ofSeconds(-60));
        String token = expiring.generateToken("ada@blossom.test", List.of("ROLE_USER"));

        assertThat(service().parse(token)).isEmpty();
    }

    @Test
    void rejectsGarbageInsteadOfThrowing() {
        JwtService service = service();

        assertThat(service.parse("no-es-un-token")).isEmpty();
        assertThat(service.parse("")).isEmpty();
        assertThat(service.parse("a.b.c")).isEmpty();
    }

    @Test
    void rolesOfIsEmptyWhenTheClaimIsMissing() {
        // Token sin el claim de roles: no debe reventar, simplemente no autoriza nada.
        String token = service().generateToken("ada@blossom.test", List.of());
        Optional<Claims> claims = service().parse(token);

        assertThat(JwtService.rolesOf(claims.orElseThrow())).isEmpty();
    }

    @Test
    void exposesTheConfiguredExpiration() {
        assertThat(service().getExpiration()).isEqualTo(Duration.ofHours(1));
    }
}
