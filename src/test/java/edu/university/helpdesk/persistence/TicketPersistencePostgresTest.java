package edu.university.helpdesk.persistence;

import edu.university.helpdesk.support.PostgresTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * IT-22 — Re-runs every IT-21 persistence integration test against PostgreSQL 16 instead of embedded H2
 * (closes R-06 for the production database, confirms the {@code @Version} conflict test there for R-07).
 * Skipped automatically when no Docker daemon is available; CI (ubuntu-latest) has Docker.
 */
@Testcontainers(disabledWithoutDocker = true)
@Import(TicketPersistenceIntegrationTest.FixedClockConfig.class)
class TicketPersistencePostgresTest extends TicketPersistenceIntegrationTest {

    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }
}
