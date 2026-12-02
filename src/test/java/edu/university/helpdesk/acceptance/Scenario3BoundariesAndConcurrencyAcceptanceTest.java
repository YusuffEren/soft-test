package edu.university.helpdesk.acceptance;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Scenario 3 — Reopening-limit boundary, SLA deadline boundary and concurrent activity
 * (UR-04, UR-05, SR-07..SR-09, SR-11, NFR-02, R-07).
 */
class Scenario3BoundariesAndConcurrencyAcceptanceTest extends AcceptanceTestBase {

    private static final String RESOLUTION = "\"note\":\"Reset the core switch port and verified link\"";

    /** Initial conditions: T-3 (CRITICAL, created 10:00, deadline 12:00) reopened twice, IN_PROGRESS with tech1. */
    private String criticalTicketReopenedTwiceAndInProgress() {
        String t3 = createTicket("Lecture hall network outage", "NETWORK", "CRITICAL", "student1");
        changeStatus(t3, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"");
        for (int reopen = 0; reopen < 2; reopen++) {
            changeStatus(t3, "IN_PROGRESS", "tech1", "TECHNICIAN", null);
            changeStatus(t3, "RESOLVED", "tech1", "TECHNICIAN", RESOLUTION);
            changeStatus(t3, "REOPENED", "student1", "REQUESTER", null);
        }
        changeStatus(t3, "IN_PROGRESS", "tech1", "TECHNICIAN", null);
        var start = get("/api/tickets/" + t3);
        assertThat((String) read(start, "$.status")).isEqualTo("IN_PROGRESS");
        assertThat((Integer) read(start, "$.reopenCount")).isEqualTo(2);
        assertThat((String) read(start, "$.slaDeadline")).isEqualTo("2026-12-01T12:00:00Z");
        return t3;
    }

    @Test
    void slaBoundaryAndReopenLimitBoundaryBehaveAsSpecified() {
        String t3 = criticalTicketReopenedTwiceAndInProgress();

        // 1. Exact SLA boundary: now == slaDeadline → not overdue (ticket and dashboard agree)
        clock.set(Instant.parse("2026-12-01T12:00:00Z"));
        assertThat((Boolean) read(get("/api/tickets/" + t3), "$.overdue")).isFalse();
        assertThat((Integer) read(get("/api/dashboard"), "$.overdueCount")).isZero();

        // 2. One second past the deadline → overdue; CRITICAL also escalates immediately (CR-01)
        clock.set(Instant.parse("2026-12-01T12:00:01Z"));
        var late = get("/api/tickets/" + t3);
        assertThat((Boolean) read(late, "$.overdue")).isTrue();
        assertThat((Boolean) read(late, "$.escalated")).isTrue();
        var dashboard = get("/api/dashboard");
        assertThat((Integer) read(dashboard, "$.overdueCount")).isEqualTo(1);
        assertThat((Integer) read(dashboard, "$.escalatedCount")).isEqualTo(1);

        // 3. tech1 resolves at 12:05 → RESOLVED, SLA clock stops, no longer overdue
        clock.set(Instant.parse("2026-12-01T12:05:00Z"));
        assertThat(changeStatus(t3, "RESOLVED", "tech1", "TECHNICIAN", RESOLUTION).getStatusCode().value()).isEqualTo(200);
        assertThat((Boolean) read(get("/api/tickets/" + t3), "$.overdue")).isFalse();

        // 4. Third reopen → 409 REOPEN_LIMIT_EXCEEDED
        var thirdReopen = changeStatus(t3, "REOPENED", "student1", "REQUESTER", null);
        assertThat(thirdReopen.getStatusCode().value()).isEqualTo(409);
        assertThat((String) read(thirdReopen, "$.code")).isEqualTo("REOPEN_LIMIT_EXCEEDED");

        // Final state: RESOLVED, reopenCount 2, dashboard accurate
        var finalState = get("/api/tickets/" + t3);
        assertThat((String) read(finalState, "$.status")).isEqualTo("RESOLVED");
        assertThat((Integer) read(finalState, "$.reopenCount")).isEqualTo(2);
        var finalDashboard = get("/api/dashboard");
        assertThat((Integer) read(finalDashboard, "$.countByStatus.RESOLVED")).isEqualTo(1);
        assertThat((Integer) read(finalDashboard, "$.overdueCount")).isZero();
    }

    @Test
    void concurrentDashboardReadsAndDuplicateResolvesLeaveConsistentState() throws Exception {
        String t3 = criticalTicketReopenedTwiceAndInProgress();
        int auditRowsBefore = auditFor(t3).size();

        // mgr1 reads the dashboard while two requests try to resolve T-3 at the same moment.
        ExecutorService pool = Executors.newFixedThreadPool(6);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Callable<ResponseEntity<String>>> calls = List.of(
                    () -> { go.await(); return changeStatus(t3, "RESOLVED", "tech1", "TECHNICIAN", RESOLUTION); },
                    () -> { go.await(); return changeStatus(t3, "RESOLVED", "mgr1", "MANAGER", RESOLUTION); },
                    () -> { go.await(); return get("/api/dashboard"); },
                    () -> { go.await(); return get("/api/dashboard"); },
                    () -> { go.await(); return get("/api/dashboard"); },
                    () -> { go.await(); return get("/api/dashboard"); });
            List<Future<ResponseEntity<String>>> futures = calls.stream().map(pool::submit).toList();
            go.countDown();

            int resolveSuccesses = 0;
            for (int i = 0; i < 2; i++) {
                ResponseEntity<String> resolve = futures.get(i).get();
                if (resolve.getStatusCode().value() == 200) {
                    resolveSuccesses++;
                } else {
                    // The loser sees either the version conflict or the already-RESOLVED state; never a 500.
                    assertThat(resolve.getStatusCode().value()).isEqualTo(409);
                    assertThat((String) read(resolve, "$.code")).isIn("CONCURRENT_UPDATE", "INVALID_STATE_TRANSITION");
                }
            }
            assertThat(resolveSuccesses).isEqualTo(1);

            for (int i = 2; i < futures.size(); i++) {
                ResponseEntity<String> read = futures.get(i).get();
                assertThat(read.getStatusCode().value()).isEqualTo(200);
                assertThat((Integer) read(read, "$.totalTickets")).isEqualTo(1);
            }
        } finally {
            pool.shutdownNow();
        }

        // No partial state: exactly one extra audit row, and the ticket is RESOLVED once.
        assertThat(auditFor(t3)).hasSize(auditRowsBefore + 1);
        assertThat((String) read(get("/api/tickets/" + t3), "$.status")).isEqualTo("RESOLVED");
        assertThat((Integer) read(get("/api/dashboard"), "$.countByStatus.RESOLVED")).isEqualTo(1);
    }
}
