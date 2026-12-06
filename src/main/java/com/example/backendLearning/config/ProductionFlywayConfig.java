package com.example.backendLearning.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import java.util.Arrays;

@Configuration
@Profile("prod")
public class ProductionFlywayConfig {

    @Bean
    FlywayMigrationStrategy migrateProductionDatabase(Environment environment) {
        return flyway -> {
            if (environment.acceptsProfiles(Profiles.of("demo"))) {
                throw new IllegalStateException("The demo profile cannot run with the prod profile");
            }

            boolean previouslySeeded = Arrays.stream(flyway.info().applied())
                    .anyMatch(migration -> "V7__seed_backend_lab_data.sql".equals(migration.getScript()));

            if (previouslySeeded) {
                Flyway.configure()
                        .configuration(flyway.getConfiguration())
                        .locations("classpath:db/migration", "classpath:db/demo")
                        .load()
                        .migrate();
            } else {
                flyway.migrate();
            }
        };
    }
}
