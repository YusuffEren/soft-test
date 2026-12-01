package edu.university.helpdesk.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TDD Cycle #5 (IT-14) — Status Transition Audit Trail (SR-10, Form-Based Spec #1 postconditions,
 * Scenario 1 final state).
 */
class TicketAuditTrailTest {

    private static final Instant T0 = Instant.parse("2026-12-01T09:00:00Z");

    private MutableUtcClock clock;
    private InMemoryAuditTrail auditTrail;
    private TicketFactory ticketFactory;
    private TicketLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        clock = new MutableUtcClock(T0);
        auditTrail = new InMemoryAuditTrail();
        ticketFactory = new TicketFactory(clock);
        lifecycleService = new TicketLifecycleService(clock, auditTrail);
    }

    private Ticket newOpenTicket() {
        return ticketFactory.create(
                "Projector HDMI port dead in B-204",
                "Projector in room B-204 shows no signal from the lectern PC",
                TicketCategory.HARDWARE,
                TicketPriority.HIGH,
                "student1"
        );
    }

    private Ticket resolvedTicket() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "mgr1", UserRole.MANAGER, "tech1");
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN,
                "Replaced damaged HDMI cable and verified signal");
        return ticket;
    }

    @Test
    void scenario1FullLifecycleRecordsOneEntryPerTransitionInOrder() {
        Ticket ticket = newOpenTicket();

        clock.advance(Duration.ofMinutes(10));
        lifecycleService.assign(ticket, "mgr1", UserRole.MANAGER, "tech1");
        clock.advance(Duration.ofMinutes(20));
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        clock.advance(Duration.ofMinutes(30));
        lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN,
                "Replaced damaged HDMI cable and verified signal");
        clock.advance(Duration.ofMinutes(40));
        lifecycleService.transition(ticket, TicketStatus.CLOSED, "student1", UserRole.REQUESTER);

        List<AuditEntry> entries = auditTrail.entriesFor(ticket.getId());

        assertThat(entries).extracting(AuditEntry::fromStatus).containsExactly(
                TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED);
        assertThat(entries).extracting(AuditEntry::toStatus).containsExactly(
                TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CLOSED);
        assertThat(entries).extracting(AuditEntry::actorId).containsExactly(
                "mgr1", "tech1", "tech1", "student1");
        assertThat(entries).extracting(AuditEntry::actorRole).containsExactly(
                UserRole.MANAGER, UserRole.TECHNICIAN, UserRole.TECHNICIAN, UserRole.REQUESTER);
        assertThat(entries).extracting(AuditEntry::timestamp).containsExactly(
                Instant.parse("2026-12-01T09:10:00Z"),
                Instant.parse("2026-12-01T09:30:00Z"),
                Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T10:40:00Z"));
        assertThat(entries).allSatisfy(entry -> assertThat(entry.ticketId()).isEqualTo(ticket.getId()));
    }

    @Test
    void resolutionEntryCarriesTrimmedNoteAndAssignmentEntryRecordsAssignee() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "mgr1", UserRole.MANAGER, "  tech1  ");
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN,
                "   Replaced damaged HDMI cable   ");

        List<AuditEntry> entries = auditTrail.entriesFor(ticket.getId());

        assertThat(entries.get(0).note()).isEqualTo("Assigned to tech1");
        assertThat(entries.get(1).note()).isNull();
        assertThat(entries.get(2).note()).isEqualTo("Replaced damaged HDMI cable");
    }

    @Test
    void reopenIsRecordedWithOptionalReasonNote() {
        Ticket ticket = resolvedTicket();

        lifecycleService.transition(ticket, TicketStatus.REOPENED, "student1", UserRole.REQUESTER,
                "Signal drops again after ten minutes");

        AuditEntry last = lastEntry(ticket);
        assertThat(last.fromStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(last.toStatus()).isEqualTo(TicketStatus.REOPENED);
        assertThat(last.actorId()).isEqualTo("student1");
        assertThat(last.note()).isEqualTo("Signal drops again after ten minutes");
    }

    @Test
    void rejectedTransitionsWriteNoAuditEntry() {
        // Form-Based Spec #1: every exception outcome is "no state change"; Scenario 1 exception flow:
        // "writes no resolution audit entry".
        Ticket open = newOpenTicket();
        assertThatThrownBy(() -> lifecycleService.transition(open, TicketStatus.CLOSED, "student1", UserRole.REQUESTER))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> lifecycleService.assign(open, "tech2", UserRole.TECHNICIAN, "tech2"))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(auditTrail.entriesFor(open.getId())).isEmpty();

        Ticket inProgress = newOpenTicket();
        lifecycleService.assign(inProgress, "mgr1", UserRole.MANAGER, "tech1");
        lifecycleService.transition(inProgress, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        assertThatThrownBy(() -> lifecycleService.transition(
                inProgress, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, "done"))
                .isInstanceOf(TicketValidationException.class);
        assertThat(auditTrail.entriesFor(inProgress.getId())).hasSize(2);
    }

    @Test
    void rejectedReopenBeyondLimitWritesNoAuditEntry() {
        Ticket ticket = resolvedTicket();
        for (int i = 0; i < TicketLifecycleService.MAX_REOPEN_COUNT; i++) {
            lifecycleService.transition(ticket, TicketStatus.REOPENED, "student1", UserRole.REQUESTER);
            lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
            lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN,
                    "Second fix attempt verified on site");
        }
        int entriesBefore = auditTrail.entriesFor(ticket.getId()).size();

        assertThatThrownBy(() -> lifecycleService.transition(
                ticket, TicketStatus.REOPENED, "student1", UserRole.REQUESTER))
                .isInstanceOf(ReopenLimitExceededException.class);

        assertThat(auditTrail.entriesFor(ticket.getId())).hasSize(entriesBefore);
        assertThat(entriesBefore).isEqualTo(3 + 3 * TicketLifecycleService.MAX_REOPEN_COUNT);
    }

    @Test
    void entriesAreIsolatedPerTicketAndReturnedListIsReadOnly() {
        Ticket first = newOpenTicket();
        Ticket second = newOpenTicket();
        lifecycleService.assign(first, "mgr1", UserRole.MANAGER, "tech1");

        assertThat(auditTrail.entriesFor(first.getId())).hasSize(1);
        assertThat(auditTrail.entriesFor(second.getId())).isEmpty();
        assertThat(auditTrail.entriesFor(UUID.randomUUID())).isEmpty();

        List<AuditEntry> view = auditTrail.entriesFor(first.getId());
        assertThatThrownBy(() -> view.add(view.get(0)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void auditEntryRejectsMissingMandatoryFields() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> new AuditEntry(null, TicketStatus.OPEN, TicketStatus.ASSIGNED,
                "mgr1", UserRole.MANAGER, T0, null))
                .isInstanceOf(NullPointerException.class).hasMessageContaining("ticketId");
        assertThatThrownBy(() -> new AuditEntry(id, null, TicketStatus.ASSIGNED,
                "mgr1", UserRole.MANAGER, T0, null))
                .isInstanceOf(NullPointerException.class).hasMessageContaining("fromStatus");
        assertThatThrownBy(() -> new AuditEntry(id, TicketStatus.OPEN, null,
                "mgr1", UserRole.MANAGER, T0, null))
                .isInstanceOf(NullPointerException.class).hasMessageContaining("toStatus");
        assertThatThrownBy(() -> new AuditEntry(id, TicketStatus.OPEN, TicketStatus.ASSIGNED,
                "mgr1", null, T0, null))
                .isInstanceOf(NullPointerException.class).hasMessageContaining("actorRole");
        assertThatThrownBy(() -> new AuditEntry(id, TicketStatus.OPEN, TicketStatus.ASSIGNED,
                "mgr1", UserRole.MANAGER, null, null))
                .isInstanceOf(NullPointerException.class).hasMessageContaining("timestamp");
    }

    private AuditEntry lastEntry(Ticket ticket) {
        List<AuditEntry> entries = auditTrail.entriesFor(ticket.getId());
        return entries.get(entries.size() - 1);
    }

    /** Deterministic UTC test clock that can be advanced between transitions (NFR-02). */
    private static final class MutableUtcClock extends Clock {
        private Instant now;

        private MutableUtcClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
