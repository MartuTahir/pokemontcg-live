package ar.edu.utn.frc.tup.piii.integration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Smoke integration test that proves the Testcontainers + Flyway wiring works
 * end to end: the PostgreSQL container boots, Spring connects to it, Flyway
 * applies its migration history, and a trivial query returns.
 *
 * <p>This is the reference example for issue #23 — future integration tests
 * (full match, mulligan, evolution, knockout, victory) extend
 * {@link AbstractIntegrationTest} the same way.
 */
class PostgresContainerIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("PostgreSQL container boots and answers a trivial query")
    void container_isRunning_selectsOne() {
        assertThat(POSTGRES.isRunning()).isTrue();

        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);

        assertThat(result).isEqualTo(1);
    }

    @Test
    @DisplayName("Flyway records its applied migrations against the container")
    void flyway_appliesMigrationHistory() {
        Integer applied = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM flyway_schema_history WHERE success = true",
            Integer.class);

        assertThat(applied).isGreaterThanOrEqualTo(1);
    }
}
