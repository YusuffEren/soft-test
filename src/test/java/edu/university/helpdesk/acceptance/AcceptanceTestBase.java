package edu.university.helpdesk.acceptance;

import com.jayway.jsonpath.JsonPath;
import edu.university.helpdesk.domain.AuditEntry;
import edu.university.helpdesk.domain.AuditTrail;
import edu.university.helpdesk.persistence.SpringDataAuditEntryRepository;
import edu.university.helpdesk.persistence.SpringDataTicketRepository;
import edu.university.helpdesk.support.MutableClock;
import edu.university.helpdesk.support.PostgresTestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * IT-22 — Acceptance tests for Scenarios 1–3 (docs/05-scenarios-and-acceptance-criteria.md). Each test drives the
 * application over real HTTP (embedded server on a random port) against PostgreSQL 16, the same stack as the
 * Docker Compose test deployment. Skipped automatically when no Docker daemon is available.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(AcceptanceTestBase.ClockConfig.class)
abstract class AcceptanceTestBase {

    static final Instant START = Instant.parse("2026-12-01T10:00:00Z");

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock(START);
        }
    }

    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }

    @Autowired
    protected TestRestTemplate http;

    @Autowired
    protected MutableClock clock;

    @Autowired
    private AuditTrail auditTrail;

    @Autowired
    private SpringDataTicketRepository ticketRows;

    @Autowired
    private SpringDataAuditEntryRepository auditRows;

    @BeforeEach
    void cleanDatabaseAndResetClock() {
        auditRows.deleteAll();
        ticketRows.deleteAll();
        clock.set(START);
    }

    protected String createTicket(String title, String category, String priority, String requester) {
        ResponseEntity<String> response = http.postForEntity("/api/tickets", json("""
                {"title":"%s","description":"Synthetic acceptance-test ticket for %s",
                 "category":"%s","priority":"%s","requesterId":"%s"}
                """.formatted(title, title, category, priority, requester)), String.class);
        if (response.getStatusCode().value() != 201) {
            throw new IllegalStateException("Ticket creation failed: " + response);
        }
        return JsonPath.read(response.getBody(), "$.id");
    }

    protected ResponseEntity<String> changeStatus(String id, String target, String actorId, String role, String extra) {
        String body = "{\"targetStatus\":\"" + target + "\",\"actorId\":\"" + actorId + "\",\"actorRole\":\"" + role + "\""
                + (extra == null ? "" : "," + extra) + "}";
        return http.exchange("/api/tickets/" + id + "/status", HttpMethod.PATCH, json(body), String.class);
    }

    /** Audit rows as stored in PostgreSQL (there is no audit HTTP endpoint yet). */
    protected List<AuditEntry> auditFor(String ticketId) {
        return auditTrail.entriesFor(UUID.fromString(ticketId));
    }

    protected ResponseEntity<String> get(String path) {
        return http.getForEntity(path, String.class);
    }

    protected static <T> T read(ResponseEntity<String> response, String jsonPath) {
        return JsonPath.read(response.getBody(), jsonPath);
    }

    private static HttpEntity<String> json(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }
}
