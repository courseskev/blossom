package com.blossom.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * Emision y verificacion de los tokens de acceso.
 *
 * El token lleva el email como subject y los roles como claim, de modo que
 * autorizar una peticion no exige ir a la base de datos. El precio es que un
 * cambio de rol no surte efecto hasta que el token caduca, lo que resulta
 * aceptable con una vigencia corta.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private static final String ROLES_CLAIM = "roles";

    private final SecretKey key;
    private final Duration expiration;

    public JwtService(@Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.expiration}") Duration expiration) {
        this.key = resolveKey(secret);
        this.expiration = expiration;
    }

    /**
     * Sin clave configurada se genera una aleatoria para esta ejecucion.
     *
     * Asi el repositorio no contiene ninguna clave de firma y la aplicacion
     * sigue arrancando sin configuracion para desarrollo. La contrapartida es
     * que los tokens dejan de ser validos al reiniciar, y que varias instancias
     * no se reconocerian entre si: cualquier despliegue real debe informar
     * APP_JWT_SECRET.
     */
    private static SecretKey resolveKey(String secret) {
        if (secret == null || secret.isBlank()) {
            log.warn("app.jwt.secret no esta configurado: se usara una clave aleatoria valida "
                    + "solo durante esta ejecucion. Informe APP_JWT_SECRET en cualquier despliegue.");
            return Jwts.SIG.HS256.key().build();
        }

        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            // HS256 exige una clave de al menos 256 bits; fallar al arrancar es
            // preferible a emitir tokens debiles sin que nadie se entere.
            throw new IllegalStateException(
                    "app.jwt.secret debe tener al menos 32 caracteres (256 bits) para HS256");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(String email, List<String> roles) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim(ROLES_CLAIM, roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(key)
                .compact();
    }

    /**
     * Devuelve las claims si el token es autentico y esta vigente, y vacio en
     * cualquier otro caso (firma invalida, caducado, malformado).
     *
     * No distingue el motivo a proposito: para el filtro todos los casos son el
     * mismo, "no autenticado", y detallarlo solo ayudaria a sondear la clave.
     */
    public Optional<Claims> parse(String token) {
        try {
            return Optional.of(Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public Duration getExpiration() {
        return expiration;
    }

    @SuppressWarnings("unchecked")
    public static List<String> rolesOf(Claims claims) {
        Object roles = claims.get(ROLES_CLAIM);
        return roles instanceof List<?> list ? (List<String>) list : List.of();
    }
}
