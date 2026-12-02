package edu.university.helpdesk.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TDD Cycle #6 (IT-17) — Service Dashboard summary and filtering (SR-11, UR-06).
 * Overdue semantics follow SR-09: {@code now > slaDeadline} and status not RESOLVED/CLOSED.
 */
class ServiceDashboardTest {

    // CRITICAL ticket created at 10:00 has slaDeadline 12:00; the clock is 1 second past it.
    private static final Instant NOW = Instant.parse("2026-12-01T12:00:01Z");
    private static final Instant TEN_AM = Instant.parse("2026-12-01T10:00:00Z");

    private InMemoryTicketRepository repository;
    private ServiceDashboardService dashboardService;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTicketRepository();
        dashboardService = new ServiceDashboardService(
                repository,
                new SlaEvaluationService(Clock.fixed(NOW, ZoneOffset.UTC))
        );
    }

    private Ticket store(TicketPriority priority, TicketStatus status, Instant createdAt) {
        Ticket ticket = new Ticket(
                UUID.randomUUID(),
                "Lab PC fails to boot",
                "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE,
                priority,
                "student1",
                status,
                0,
                createdAt,
                createdAt.plus(priority.slaDuration())
        );
        return repository.save(ticket);
    }

    @Test
    void emptyRepositoryReportsZeroForEveryStatusAndPriority() {
        DashboardSummary summary = dashboardService.summarize(null, null);

        assertThat(summary.totalTickets()).isZero();
        assertThat(summary.overdueCount()).isZero();
        assertThat(summary.countByStatus()).containsOnlyKeys(TicketStatus.values()).allSatisfy((s, c) -> assertThat(c).isZero());
        assertThat(summary.countByPriority()).containsOnlyKeys(TicketPriority.values()).allSatisfy((p, c) -> assertThat(c).isZero());
    }

    @Test
    void groupsTicketsByStatusAndPriority() {
        store(TicketPriority.HIGH, TicketStatus.OPEN, NOW);
        store(TicketPriority.HIGH, TicketStatus.IN_PROGRESS, NOW);
        store(TicketPriority.LOW, TicketStatus.OPEN, NOW);
        store(TicketPriority.CRITICAL, TicketStatus.CLOSED, TEN_AM);

        DashboardSummary summary = dashboardService.summarize(null, null);

        assertThat(summary.totalTickets()).isEqualTo(4);
        assertThat(summary.countByStatus())
                .containsEntry(TicketStatus.OPEN, 2L)
                .containsEntry(TicketStatus.IN_PROGRESS, 1L)
                .containsEntry(TicketStatus.CLOSED, 1L)
                .containsEntry(TicketStatus.RESOLVED, 0L);
        assertThat(summary.countByPriority())
                .containsEntry(TicketPriority.HIGH, 2L)
                .containsEntry(TicketPriority.LOW, 1L)
                .containsEntry(TicketPriority.CRITICAL, 1L)
                .containsEntry(TicketPriority.MEDIUM, 0L);
    }

    @Test
    void overdueCountsOnlyActiveTicketsStrictlyPastDeadline() {
        store(TicketPriority.CRITICAL, TicketStatus.IN_PROGRESS, TEN_AM);                  // 1 s overdue -> counted
        store(TicketPriority.CRITICAL, TicketStatus.REOPENED, TEN_AM);                     // active, overdue -> counted
        store(TicketPriority.CRITICAL, TicketStatus.ASSIGNED, TEN_AM.plusSeconds(1));      // now == deadline -> on time
        store(TicketPriority.CRITICAL, TicketStatus.RESOLVED, TEN_AM);                     // SLA stopped
        store(TicketPriority.CRITICAL, TicketStatus.CLOSED, TEN_AM);                       // SLA stopped
        store(TicketPriority.LOW, TicketStatus.OPEN, TEN_AM);                              // deadline in 3 days

        DashboardSummary summary = dashboardService.summarize(null, null);

        assertThat(summary.totalTickets()).isEqualTo(6);
        assertThat(summary.overdueCount()).isEqualTo(2);
    }

    @Test
    void statusFilterRestrictsAllCounts() {
        store(TicketPriority.CRITICAL, TicketStatus.IN_PROGRESS, TEN_AM);
        store(TicketPriority.HIGH, TicketStatus.IN_PROGRESS, NOW);
        store(TicketPriority.CRITICAL, TicketStatus.OPEN, TEN_AM);

        DashboardSummary summary = dashboardService.summarize(TicketStatus.IN_PROGRESS, null);

        assertThat(summary.totalTickets()).isEqualTo(2);
        assertThat(summary.countByStatus()).containsEntry(TicketStatus.IN_PROGRESS, 2L).containsEntry(TicketStatus.OPEN, 0L);
        assertThat(summary.countByPriority()).containsEntry(TicketPriority.CRITICAL, 1L).containsEntry(TicketPriority.HIGH, 1L);
        assertThat(summary.overdueCount()).isEqualTo(1);
    }

    @Test
    void priorityFilterRestrictsAllCounts() {
        store(TicketPriority.CRITICAL, TicketStatus.IN_PROGRESS, TEN_AM);
        store(TicketPriority.CRITICAL, TicketStatus.OPEN, TEN_AM);
        store(TicketPriority.LOW, TicketStatus.OPEN, TEN_AM);

        DashboardSummary summary = dashboardService.summarize(null, TicketPriority.CRITICAL);

        assertThat(summary.totalTickets()).isEqualTo(2);
        assertThat(summary.countByPriority()).containsEntry(TicketPriority.CRITICAL, 2L).containsEntry(TicketPriority.LOW, 0L);
        assertThat(summary.overdueCount()).isEqualTo(2);
    }

    @Test
    void combinedStatusAndPriorityFilters() {
        store(TicketPriority.CRITICAL, TicketStatus.OPEN, TEN_AM);
        store(TicketPriority.CRITICAL, TicketStatus.IN_PROGRESS, TEN_AM);
        store(TicketPriority.LOW, TicketStatus.OPEN, TEN_AM);

        DashboardSummary summary = dashboardService.summarize(TicketStatus.OPEN, TicketPriority.CRITICAL);

        assertThat(summary.totalTickets()).isEqualTo(1);
        assertThat(summary.overdueCount()).isEqualTo(1);
        assertThat(summary.escalatedCount()).isEqualTo(1);
    }

    @Test
    void escalatedCountFollowsCr01PriorityEscalationPolicy() {
        // NOW = 12:00:01Z
        store(TicketPriority.CRITICAL, TicketStatus.IN_PROGRESS, TEN_AM);                  // 1s overdue -> overdue & escalated
        store(TicketPriority.HIGH, TicketStatus.OPEN, Instant.parse("2026-12-01T03:00:00Z")); // deadline 11:00 -> 60m1s overdue -> escalated
        store(TicketPriority.HIGH, TicketStatus.OPEN, Instant.parse("2026-12-01T03:30:00Z")); // deadline 11:30 -> 30m1s overdue -> overdue, NOT escalated
        store(TicketPriority.LOW, TicketStatus.OPEN, Instant.parse("2026-11-20T00:00:00Z"));  // overdue, NEVER escalated

        DashboardSummary summary = dashboardService.summarize(null, null);

        assertThat(summary.totalTickets()).isEqualTo(4);
        assertThat(summary.overdueCount()).isEqualTo(4);
        assertThat(summary.escalatedCount()).isEqualTo(2);
    }
}
