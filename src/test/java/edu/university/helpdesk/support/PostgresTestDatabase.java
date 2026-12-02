package edu.university.helpdesk.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * One PostgreSQL 16 container shared by every PostgreSQL-backed test class in the JVM (IT-22). It is started
 * lazily, so test classes skipped by {@code @Testcontainers(disabledWithoutDocker = true)} never touch Docker.
 * Testcontainers' Ryuk sidecar removes the container when the test JVM exits.
 */
public final class PostgresTestDatabase {

    private static PostgreSQLContainer<?> container;

    private PostgresTestDatabase() {
    }

    public static synchronized void register(DynamicPropertyRegistry registry) {
        if (container == null) {
            container = new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("helpdesk")
                    .withUsername("helpdesk")
                    .withPassword("test-only");
            container.start();
        }
        registry.add("spring.datasource.url", container::getJdbcUrl);
        registry.add("spring.datasource.username", container::getUsername);
        registry.add("spring.datasource.password", container::getPassword);
    }
}
