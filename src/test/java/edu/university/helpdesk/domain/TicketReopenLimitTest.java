package edu.university.helpdesk.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TDD Cycle #3 (IT-16) — Ticket Reopening Limit (SR-07, AC-16.1, AC-16.2, Decision Table R7–R9).
 */
class TicketReopenLimitTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final String OWNER = "student1";
    private static final String TECHNICIAN = "tech1";

    private TicketFactory ticketFactory;
    private TicketLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        ticketFactory = new TicketFactory(fixedClock);
        lifecycleService = new TicketLifecycleService(fixedClock);
    }

    private Ticket newResolvedTicket() {
        Ticket ticket = ticketFactory.create(
                "Lab PC fails to boot",
                "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE,
                TicketPriority.MEDIUM,
                OWNER
        );
        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, TECHNICIAN);
        resolveAgain(ticket);
        return ticket;
    }

    private void resolveAgain(Ticket ticket) {
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, TECHNICIAN, UserRole.TECHNICIAN);
        lifecycleService.transition(
                ticket,
                TicketStatus.RESOLVED,
                TECHNICIAN,
                UserRole.TECHNICIAN,
                "Reimaged disk and verified clean boot"
        );
    }

    private Ticket resolvedTicketWithReopenCount(int reopenCount) {
        return new Ticket(
                UUID.randomUUID(),
                "Lab PC fails to boot",
                "PC #12 in Lab C shows blue screen on startup",
                TicketCategory.HARDWARE,
                TicketPriority.MEDIUM,
                OWNER,
                TicketStatus.RESOLVED,
                reopenCount,
                FIXED_NOW,
                FIXED_NOW.plus(TicketPriority.MEDIUM.slaDuration())
        );
    }

    @Test
    void ownerFirstReopenMovesResolvedToReopenedAndIncrementsCount() {
        Ticket ticket = newResolvedTicket();
        assertThat(ticket.getReopenCount()).isZero();

        lifecycleService.transition(ticket, TicketStatus.REOPENED, OWNER, UserRole.REQUESTER);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.REOPENED);
        assertThat(ticket.getReopenCount()).isEqualTo(1);
    }

    @Test
    void managerCanReopenResolvedTicketAndIncrementsCount() {
        Ticket ticket = newResolvedTicket();

        lifecycleService.transition(ticket, TicketStatus.REOPENED, "manager1", UserRole.MANAGER);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.REOPENED);
        assertThat(ticket.getReopenCount()).isEqualTo(1);
    }

    @Test
    void secondReopenIsAllowedAndBringsCountToTwo() {
        // AC-16.1: RESOLVED ticket with reopenCount = 1 -> REOPENED, reopenCount = 2
        Ticket ticket = resolvedTicketWithReopenCount(1);

        lifecycleService.transition(ticket, TicketStatus.REOPENED, OWNER, UserRole.REQUESTER);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.REOPENED);
        assertThat(ticket.getReopenCount()).isEqualTo(2);
    }

    @Test
    void thirdReopenIsRejectedAndKeepsResolvedStateAndCount() {
        // AC-16.2 / R8: reopenCount == 2 -> REOPEN_LIMIT_EXCEEDED, no state change
        Ticket ticket = resolvedTicketWithReopenCount(2);

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.REOPENED, OWNER, UserRole.REQUESTER))
                .isInstanceOf(ReopenLimitExceededException.class)
                .hasMessageContaining("REOPEN_LIMIT_EXCEEDED");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isEqualTo(2);
    }

    @Test
    void managerOverrideStillRespectsReopenLimit() {
        Ticket ticket = resolvedTicketWithReopenCount(2);

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.REOPENED, "manager1", UserRole.MANAGER))
                .isInstanceOf(ReopenLimitExceededException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isEqualTo(2);
    }

    @Test
    void fullCycleAllowsExactlyTwoReopeningsThenRejectsThird() {
        Ticket ticket = newResolvedTicket();

        lifecycleService.transition(ticket, TicketStatus.REOPENED, OWNER, UserRole.REQUESTER);
        resolveAgain(ticket);
        lifecycleService.transition(ticket, TicketStatus.REOPENED, OWNER, UserRole.REQUESTER);
        resolveAgain(ticket);
        assertThat(ticket.getReopenCount()).isEqualTo(2);

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.REOPENED, OWNER, UserRole.REQUESTER))
                .isInstanceOf(ReopenLimitExceededException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isEqualTo(2);
    }

    @Test
    void nonOwnerRequesterCannotReopenAndCountIsUnchanged() {
        // R9: another requester -> UNAUTHORIZED_TRANSITION
        Ticket ticket = newResolvedTicket();

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.REOPENED, "student2", UserRole.REQUESTER))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isZero();
    }
}
