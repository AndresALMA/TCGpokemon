package ar.edu.utn.frc.tup.piii.configs;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Clears failed migration entries from Flyway schema history before migrating.
 * repair() is idempotent: it only removes FAILED entries and recalculates checksums
 * for changed scripts; it never re-runs migrations or modifies application data.
 */
@Configuration
@Profile("prod")
public class FlywayRepairConfig {

    @Bean
    public FlywayMigrationStrategy repairThenMigrate() {
        return flyway -> {
            flyway.repair();
            flyway.migrate();
        };
    }
}
