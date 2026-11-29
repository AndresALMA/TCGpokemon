package ar.edu.utn.frc.tup.piii.support;

import ar.edu.utn.frc.tup.piii.repositories.DockerAvailableCondition;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * Base class for all PostgreSQL-backed integration tests.
 *
 * <p>Holds a single, JVM-wide {@link PostgreSQLContainer} that is started once and reused by every
 * subclass. Previously each integration test declared its own {@code @Container}, so a full
 * {@code mvn test} run spun up and tore down ~10 containers in one JVM, which made the suite flaky
 * with intermittent "Connection refused" failures at context load. Sharing one container removes
 * that churn.
 *
 * <p><strong>Isolation:</strong> a shared container alone would be unsafe — some tests assert exact
 * global row counts (e.g. {@code PostgresFlywayIntegrationTest}) while others insert players or call
 * {@code deleteAll()}. To keep every test class fully isolated, this base creates a brand-new
 * database inside the shared container for each Spring context build (see
 * {@link #freshDatabaseProperties(DynamicPropertyRegistry)}). Flyway then migrates that pristine
 * database from scratch, so exact-count assertions hold per class.
 *
 * <p>{@link DirtiesContext} with {@link DirtiesContext.ClassMode#BEFORE_CLASS} is required, not
 * cosmetic: the inherited {@link DynamicPropertySource} method is identical across subclasses, so
 * Spring's {@code DynamicPropertiesContextCustomizer} would otherwise let classes with matching
 * configuration share one cached context — and therefore one database — defeating the per-class
 * isolation above. Forcing a fresh context per class re-runs the dynamic property method and yields
 * a fresh database for each class.
 *
 * <p>The container is intentionally <em>not</em> annotated with {@code @Container} /
 * {@code @Testcontainers}: JUnit must never stop it between classes. Testcontainers' Ryuk reaps it at
 * JVM exit. Startup is guarded by {@link DockerClientFactory#isDockerAvailable()} so the static
 * initializer never throws on machines without Docker, and {@link DockerAvailableCondition} skips the
 * tests cleanly in that case.
 */
@ExtendWith(DockerAvailableCondition.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
public abstract class AbstractPostgresIntegrationTest {

    /**
     * Single shared container for the whole JVM run. {@code null} when Docker is unavailable, in
     * which case {@link DockerAvailableCondition} skips the tests before any context loads, so the
     * {@link DynamicPropertySource} method below is never invoked.
     */
    protected static final PostgreSQLContainer<?> POSTGRES;

    static {
        if (DockerClientFactory.instance().isDockerAvailable()) {
            POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
            POSTGRES.start();
        } else {
            POSTGRES = null;
        }
    }

    /**
     * Creates a fresh, empty database inside the shared container for the current Spring context and
     * points the datasource at it. Runs once per context build (i.e. once per test class, thanks to
     * {@link DirtiesContext}). Flyway migrates this database from scratch, guaranteeing a pristine
     * seed for every class.
     */
    @DynamicPropertySource
    static void freshDatabaseProperties(DynamicPropertyRegistry registry) {
        String databaseName = "test_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);

        String jdbcUrl = "jdbc:postgresql://" + POSTGRES.getHost() + ":"
                + POSTGRES.getFirstMappedPort() + "/" + databaseName;

        registry.add("spring.datasource.url", () -> jdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driverClassName", POSTGRES::getDriverClassName);
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
    }

    /**
     * Opens an admin connection to the container's default database and issues {@code CREATE
     * DATABASE}. This runs in autocommit mode (the JDBC default) because {@code CREATE DATABASE}
     * cannot execute inside a transaction block.
     */
    private static void createDatabase(String databaseName) {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to create fresh test database: " + databaseName, e);
        }
    }
}
