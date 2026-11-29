package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Integration test that verifies Flyway migrations against a real PostgreSQL instance via
 * Testcontainers, and that card seed data and demo players are correctly loaded.
 * <p>
 * Runs Flyway V1–V8 against a fresh PostgreSQL container and asserts the resulting row counts.
 * Uses {@code ddl-auto=none} to avoid Hibernate JSONB-type validation conflicts (JSONB columns
 * mapped with {@code @JdbcTypeCode(SqlTypes.JSON)} are valid at runtime but may fail static
 * schema comparison in Hibernate 6).
 * <p>
 * Automatically skipped when Docker is not running, preventing ApplicationContext load failures in
 * local dev environments without Docker.
 */
@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true",
        "pokemon.tcg.sync.enabled=false"
})
class PostgresFlywayIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Test
    void flyway_ShouldLoadSupportedCatalogAndDemoPlayers() {
        assertEquals(462, cardRepository.count());
        assertEquals(150, cardRepository.countBySetCode("xy1"));
        assertEquals(105, cardRepository.countBySetCode("bw10"));
        assertEquals(207, cardRepository.countBySetCode("sv3pt5"));
        assertEquals(2, playerRepository.count());
    }
}
