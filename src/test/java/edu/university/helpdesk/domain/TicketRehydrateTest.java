package edu.university.helpdesk.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * IT-21 — {@link Ticket#rehydrate} restores every stored field, including those set by lifecycle transitions,
 * so a ticket loaded by a persistence adapter behaves like the one that was saved (SR-10).
 */
class TicketRehydrateTest {

    @Test
    void rehydrateRestoresCreationAndLifecycleFields() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-01T09:00:00Z");
        Instant resolvedAt = Instant.parse("2026-12-01T10:30:00Z");

        Ticket ticket = Ticket.rehydrate(
                id, "Lab PC fails to boot", "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE, TicketPriority.MEDIUM, "student1", "tech1",
                TicketStatus.RESOLVED, 1, createdAt, createdAt.plus(TicketPriority.MEDIUM.slaDuration()),
                "Reimaged disk and verified clean boot", resolvedAt
        );

        assertThat(ticket.getId()).isEqualTo(id);
        assertThat(ticket.getRequesterId()).isEqualTo("student1");
        assertThat(ticket.getAssigneeId()).isEqualTo("tech1");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isEqualTo(1);
        assertThat(ticket.getSlaDeadline()).isEqualTo(Instant.parse("2026-12-02T09:00:00Z"));
        assertThat(ticket.getResolutionNote()).isEqualTo("Reimaged disk and verified clean boot");
        assertThat(ticket.getResolvedAt()).isEqualTo(resolvedAt);
    }

    @Test
    void rehydratedTicketKeepsEnforcingTheReopenLimit() {
        Ticket ticket = Ticket.rehydrate(
                UUID.randomUUID(), "Lab PC fails to boot", "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE, TicketPriority.MEDIUM, "student1", "tech1",
                TicketStatus.RESOLVED, TicketLifecycleService.MAX_REOPEN_COUNT,
                Instant.parse("2026-12-01T09:00:00Z"), Instant.parse("2026-12-02T09:00:00Z"),
                "Reimaged disk and verified clean boot", Instant.parse("2026-12-01T10:30:00Z")
        );

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new TicketLifecycleService().transition(
                        ticket, TicketStatus.REOPENED, "student1", UserRole.REQUESTER))
                .isInstanceOf(ReopenLimitExceededException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }
}
