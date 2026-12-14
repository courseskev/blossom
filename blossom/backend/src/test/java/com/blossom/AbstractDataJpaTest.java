package com.blossom;

import com.blossom.config.JpaConfig;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base de los tests de capa de persistencia.
 *
 * @DataJpaTest carga solo JPA y los repositorios, sin servicios ni controladores,
 * y envuelve cada test en una transaccion que se deshace al terminar.
 *
 * replace = NONE desactiva la base embebida que @DataJpaTest sustituiria por
 * defecto: aqui se quiere el mismo Postgres que produccion, porque H2 no reproduce
 * el SQL que genera ProductSpecification (lower(), like, numeric).
 *
 * El contenedor es el mismo estatico que usa AbstractIntegrationTest, por la misma
 * razon: uno por JVM, no uno por clase.
 *
 * @Import(JpaConfig.class) es necesario: el slice de @DataJpaTest no recoge las
 * clases @Configuration del proyecto, asi que sin esto @EnableJpaAuditing no se
 * activa y createdAt/updatedAt llegan nulos a columnas not null.
 */
@Testcontainers
@DataJpaTest
@Import(JpaConfig.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
public abstract class AbstractDataJpaTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }
}
