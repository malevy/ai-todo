package net.malevy.todo;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Test configuration that provides an embedded PostgreSQL database.
 * Liquibase migrations are applied automatically by Spring Boot's auto-configuration.
 */
@TestConfiguration
public class EmbeddedPostgresConfiguration {

    private EmbeddedPostgres embeddedPostgres;

    @Bean
    @Primary
    public DataSource embeddedPostgresDataSource() throws Exception {
        // Create embedded PostgreSQL instance
        embeddedPostgres = EmbeddedPostgres.builder()
                .start();

        // Return the datasource - Spring Boot will automatically apply Liquibase migrations
        return embeddedPostgres.getPostgresDatabase();
    }

    @PreDestroy
    public void cleanup() throws Exception {
        if (embeddedPostgres != null) {
            embeddedPostgres.close();
        }
    }
}
