package edu.university.helpdesk.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression tests for the PR #10 review finding: free-text notes and user IDs had no maximum length in the
 * domain, so values longer than the database columns (note 1000, IDs 255) failed at commit with a 500.
 */
class InputLengthLimitTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T09:00:00Z"), ZoneOffset.UTC);

    private TicketFactory factory;
    private TicketLifecycleService lifecycle;

    @BeforeEach
    void setUp() {
        factory = new TicketFactory(CLOCK);
        lifecycle = new TicketLifecycleService(CLOCK);
    }

    private Ticket inProgressTicket() {
        Ticket ticket = factory.create("Lab PC fails to boot", "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE, TicketPriority.MEDIUM, "student1");
        lifecycle.assign(ticket, "mgr1", UserRole.MANAGER, "tech1");
        lifecycle.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        return ticket;
    }

    @Test
    void resolutionNoteAtMaximumLengthIsAccepted() {
        Ticket ticket = inProgressTicket();

        lifecycle.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, "x".repeat(1000));

        assertThat(ticket.getResolutionNote()).hasSize(1000);
    }

    @Test
    void resolutionNoteOverMaximumLengthIsRejectedWithoutStateChange() {
        Ticket ticket = inProgressTicket();

        assertThatThrownBy(() -> lifecycle.transition(
                ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, "x".repeat(1001)))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("1000");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void optionalNoteOverMaximumLengthIsRejectedWithoutStateChange() {
        Ticket ticket = inProgressTicket();
        lifecycle.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, "Reimaged the disk");

        assertThatThrownBy(() -> lifecycle.transition(
                ticket, TicketStatus.REOPENED, "student1", UserRole.REQUESTER, "y".repeat(1001)))
                .isInstanceOf(TicketValidationException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isZero();
    }

    @Test
    void requesterIdOverMaximumLengthIsRejected() {
        assertThatThrownBy(() -> factory.create("Lab PC fails to boot", "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE, TicketPriority.MEDIUM, "s".repeat(256)))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("requester");
    }

    @Test
    void assigneeIdOverMaximumLengthIsRejectedWithoutStateChange() {
        Ticket ticket = factory.create("Lab PC fails to boot", "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE, TicketPriority.MEDIUM, "student1");

        assertThatThrownBy(() -> lifecycle.assign(ticket, "mgr1", UserRole.MANAGER, "t".repeat(256)))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("assignee");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
    }
}
