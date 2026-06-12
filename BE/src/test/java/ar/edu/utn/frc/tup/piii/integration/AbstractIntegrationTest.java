package ar.edu.utn.frc.tup.piii.integration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for backend integration tests that need a real PostgreSQL database.
 *
 * <p>The container follows the Testcontainers <strong>singleton</strong> pattern:
 * it is started once in a static initializer and never stopped, so every
 * {@code @SpringBootTest} context in the JVM binds to the same mapped host port.
 * Ryuk reaps it on JVM exit.
 *
 * <p>This deliberately avoids JUnit's {@code @Container} lifecycle. With a static
 * {@code @Container}, the {@code @Testcontainers} extension stops the container
 * after each test class and starts it again for the next, which reassigns the
 * mapped port (e.g. {@code 32769 -> 32770}). Spring's context cache, however,
 * keeps {@code @SpringBootTest} contexts alive across classes with their
 * {@code @ServiceConnection} datasource bound to the original port — so a later
 * test class would hit a port nothing listens on, surfacing as an intermittent
 * {@code "Connection to localhost:NNNNN refused"}. A never-restarted singleton
 * removes that race entirely.
 *
 * <p>Spring Boot wires the container's JDBC URL, username and password
 * automatically through {@link ServiceConnection}, so the datasource defined for
 * the H2 unit-test profile is overridden at runtime.
 *
 * <p>Unlike the plain unit tests (in-memory H2, schema built by Hibernate), this
 * stack runs the real Flyway migrations against PostgreSQL, exercising the same
 * persistence path used in production.
 *
 * <p>{@code disabledWithoutDocker = true} makes these tests skip — instead of
 * fail — when no Docker daemon is reachable, so a quick local {@code mvn test}
 * without Docker stays green while CI (which has Docker) runs them for real. The
 * static initializer is guarded by the same Docker check so class loading does
 * not blow up when Docker is absent.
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

    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        // Guarded so class loading without Docker does not throw; in that case
        // @Testcontainers(disabledWithoutDocker = true) skips the tests anyway.
        if (DockerClientFactory.instance().isDockerAvailable()) {
            POSTGRES.start();
        }
    }
}
