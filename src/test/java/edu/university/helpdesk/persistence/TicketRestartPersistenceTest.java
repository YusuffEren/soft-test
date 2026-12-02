package edu.university.helpdesk.persistence;

import com.jayway.jsonpath.JsonPath;
import edu.university.helpdesk.HelpDeskApplication;
import edu.university.helpdesk.domain.AuditEntry;
import edu.university.helpdesk.domain.AuditTrail;
import edu.university.helpdesk.domain.TicketStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * IT-21 — SR-10 "state survives application restarts". The application is started twice on the same
 * file-based H2 database: the first run drives the REST API over real HTTP, is shut down completely, and the
 * second run must serve the same ticket state and audit trail.
 */
class TicketRestartPersistenceTest {

    private final HttpClient http = HttpClient.newHttpClient();

    @TempDir
    Path dataDir;

    private ConfigurableApplicationContext startApplication() {
        String dbPath = dataDir.resolve("helpdesk").toAbsolutePath().toString().replace('\\', '/');
        return new SpringApplicationBuilder(HelpDeskApplication.class)
                .properties(
                        "server.port=0",
                        "spring.datasource.url=jdbc:h2:file:" + dbPath,
                        "spring.datasource.username=sa",
                        "spring.datasource.password=",
                        "spring.jpa.hibernate.ddl-auto=update"
                )
                .run();
    }

    private String baseUrl(ConfigurableApplicationContext context) {
        return "http://localhost:" + context.getEnvironment().getProperty("local.server.port") + "/api/tickets";
    }

    private HttpResponse<String> send(String method, String url, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).header("Content-Type", "application/json");
        request = json == null ? request.GET() : request.method(method, HttpRequest.BodyPublishers.ofString(json));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private void changeStatus(String url, String json) throws Exception {
        assertThat(send("PATCH", url + "/status", json).statusCode()).isEqualTo(200);
    }

    @Test
    void ticketStateAndAuditTrailSurviveAnApplicationRestart() throws Exception {
        UUID id;
        try (ConfigurableApplicationContext firstRun = startApplication()) {
            HttpResponse<String> created = send("POST", baseUrl(firstRun), """
                    {"title":"Lab PC fails to boot","description":"PC #12 in Lab C shows blue screen on startup",
                     "category":"HARDWARE","priority":"MEDIUM","requesterId":"student1"}
                    """);
            assertThat(created.statusCode()).isEqualTo(201);
            id = UUID.fromString(JsonPath.read(created.body(), "$.id"));

            String ticketUrl = baseUrl(firstRun) + "/" + id;
            changeStatus(ticketUrl, """
                    {"targetStatus":"ASSIGNED","actorId":"mgr1","actorRole":"MANAGER","assigneeId":"tech1"}""");
            changeStatus(ticketUrl, """
                    {"targetStatus":"IN_PROGRESS","actorId":"tech1","actorRole":"TECHNICIAN"}""");
            changeStatus(ticketUrl, """
                    {"targetStatus":"RESOLVED","actorId":"tech1","actorRole":"TECHNICIAN",
                     "note":"Reimaged disk and verified clean boot"}""");
            changeStatus(ticketUrl, """
                    {"targetStatus":"REOPENED","actorId":"student1","actorRole":"REQUESTER",
                     "note":"Blue screen came back after lunch"}""");
        }

        try (ConfigurableApplicationContext secondRun = startApplication()) {
            HttpResponse<String> reloaded = send("GET", baseUrl(secondRun) + "/" + id, null);
            assertThat(reloaded.statusCode()).isEqualTo(200);
            String body = reloaded.body();
            assertThat((String) JsonPath.read(body, "$.status")).isEqualTo("REOPENED");
            assertThat((String) JsonPath.read(body, "$.assigneeId")).isEqualTo("tech1");
            assertThat((Integer) JsonPath.read(body, "$.reopenCount")).isEqualTo(1);
            assertThat((String) JsonPath.read(body, "$.resolutionNote"))
                    .isEqualTo("Reimaged disk and verified clean boot");

            List<AuditEntry> audit = secondRun.getBean(AuditTrail.class).entriesFor(id);
            assertThat(audit).extracting(AuditEntry::toStatus).containsExactly(
                    TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.REOPENED);
            assertThat(audit.get(3).note()).isEqualTo("Blue screen came back after lunch");
        }
    }
}
