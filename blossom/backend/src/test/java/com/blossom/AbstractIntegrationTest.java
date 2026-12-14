package com.blossom;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base de los tests de integracion.
 *
 * El contenedor es estatico y se declara una sola vez: Testcontainers lo arranca
 * al cargar la clase y lo reutiliza en todas las subclases, en vez de levantar un
 * Postgres por clase de test. No se llama a stop(): Ryuk lo retira al terminar la JVM.
 *
 * @ServiceConnection sustituye al @DynamicPropertySource manual, registrando url,
 * usuario y password del contenedor en el contexto de Spring.
 */
@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }
}
