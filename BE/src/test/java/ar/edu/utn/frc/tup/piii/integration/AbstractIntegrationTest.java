package ar.edu.utn.frc.tup.piii.integration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for backend integration tests that need a real PostgreSQL database.
 *
 * <p>A single PostgreSQL container is shared across every subclass: because the
 * field is {@code static}, Testcontainers starts the container once per JVM and
 * reuses it, keeping the suite fast. Spring Boot wires the container's JDBC URL,
 * username and password automatically through {@link ServiceConnection}, so the
 * datasource defined for the H2 unit-test profile is overridden at runtime.
 *
 * <p>Unlike the plain unit tests (in-memory H2, schema built by Hibernate), this
 * stack runs the real Flyway migrations against PostgreSQL, exercising the same
 * persistence path used in production.
 *
 * <p>{@code disabledWithoutDocker = true} makes these tests skip — instead of
 * fail — when no Docker daemon is reachable, so a quick local {@code mvn test}
 * without Docker stays green while CI (which has Docker) runs them for real.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
    "spring.flyway.enabled=true",
    "spring.jpa.hibernate.ddl-auto=none",
    // The shared H2 unit-test profile sets this to true (deferred data.sql init).
    // With Flyway enabled that produces a circular depends-on between the 'flyway'
    // and 'entityManagerFactory' beans, so it must be off for the Postgres profile.
    "spring.jpa.defer-datasource-initialization=false",
    "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect"
})
public abstract class AbstractIntegrationTest {

    @Container
    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine");
}
