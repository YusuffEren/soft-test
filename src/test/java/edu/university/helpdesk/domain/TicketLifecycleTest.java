package edu.university.helpdesk.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TDD Cycle #2 (IT-13) — Ticket State Transition Machine & Role Permissions (SR-03, SR-04, SR-05, SR-06).
 */
class TicketLifecycleTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-01T10:00:00Z");
    private TicketFactory ticketFactory;
    private TicketLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        ticketFactory = new TicketFactory(fixedClock);
        lifecycleService = new TicketLifecycleService(fixedClock);
    }

    private Ticket newOpenTicket() {
        return ticketFactory.create(
                "Projector HDMI port broken",
                "Classroom B204 projector does not detect HDMI signal from lectern PC",
                TicketCategory.HARDWARE,
                TicketPriority.HIGH,
                "student1"
        );
    }

    @Test
    void managerCanAssignOpenTicketToTechnician() {
        Ticket ticket = newOpenTicket();

        Ticket updated = lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");

        assertThat(updated.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(updated.getAssigneeId()).isEqualTo("tech1");
    }

    @Test
    void requesterAndTechnicianCannotAssignOpenTicket() {
        Ticket ticket = newOpenTicket();

        assertThatThrownBy(() -> lifecycleService.assign(ticket, "student1", UserRole.REQUESTER, "tech1"))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getAssigneeId()).isNull();

        assertThatThrownBy(() -> lifecycleService.assign(ticket, "tech1", UserRole.TECHNICIAN, "tech1"))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getAssigneeId()).isNull();
    }

    @Test
    void assignRejectsBlankAssigneeId() {
        Ticket ticket = newOpenTicket();

        assertThatThrownBy(() -> lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "   "))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("assignee");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void allowsValidLifecycleFlowFromOpenToClosed() {
        Ticket ticket = newOpenTicket();

        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);

        lifecycleService.transition(
                ticket,
                TicketStatus.RESOLVED,
                "tech1",
                UserRole.TECHNICIAN,
                "Replaced faulty HDMI cable and verified signal"
        );
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getResolutionNote()).isEqualTo("Replaced faulty HDMI cable and verified signal");
        assertThat(ticket.getResolvedAt()).isEqualTo(FIXED_NOW);

        lifecycleService.transition(ticket, TicketStatus.CLOSED, "student1", UserRole.REQUESTER);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void allowsReopenByOwnerAndResumeByAssignedTechnician() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        lifecycleService.transition(
                ticket,
                TicketStatus.RESOLVED,
                "tech1",
                UserRole.TECHNICIAN,
                "Replaced HDMI adapter on lectern"
        );

        lifecycleService.transition(ticket, TicketStatus.REOPENED, "student1", UserRole.REQUESTER);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.REOPENED);

        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void rejectsInvalidStateJumpsAndPreservesExistingState() {
        Ticket ticket = newOpenTicket();

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.CLOSED, "manager1", UserRole.MANAGER))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);

        assertThatThrownBy(() -> lifecycleService.transition(
                ticket,
                TicketStatus.RESOLVED,
                "manager1",
                UserRole.MANAGER,
                "Trying to resolve without starting work"
        ))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);

        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");
        assertThatThrownBy(() -> lifecycleService.transition(
                ticket,
                TicketStatus.RESOLVED,
                "tech1",
                UserRole.TECHNICIAN,
                "Skipping IN_PROGRESS state should fail"
        ))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
    }

    @Test
    void otherTechnicianCannotStartOrResolveAnotherTechniciansTicket() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech2", UserRole.TECHNICIAN))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);

        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);

        assertThatThrownBy(() -> lifecycleService.transition(
                ticket,
                TicketStatus.RESOLVED,
                "tech2",
                UserRole.TECHNICIAN,
                "Unauthorized resolution attempt by tech2"
        ))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void nonOwnerRequesterCannotReopenOrCloseAnotherUsersTicket() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        lifecycleService.transition(
                ticket,
                TicketStatus.RESOLVED,
                "tech1",
                UserRole.TECHNICIAN,
                "Verified projector output with spare cable"
        );

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.REOPENED, "student2", UserRole.REQUESTER))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.CLOSED, "student2", UserRole.REQUESTER))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }

    @Test
    void rejectsMissingBlankOrShortResolutionNoteAndKeepsInProgress() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, null))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("Resolution note");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, "   "))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("Resolution note");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, "  123456789  "))
                .isInstanceOf(TicketValidationException.class)
                .hasMessageContaining("10");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void acceptsExactTenCharacterResolutionNoteAndManagerCanClose() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");
        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "manager1", UserRole.MANAGER);
        lifecycleService.transition(ticket, TicketStatus.RESOLVED, "manager1", UserRole.MANAGER, "  1234567890  ");

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getResolutionNote()).isEqualTo("1234567890");

        lifecycleService.transition(ticket, TicketStatus.CLOSED, "manager1", UserRole.MANAGER);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void rejectsCrossRoleUnauthorizedTransitionsAndNonOpenAssignment() {
        Ticket ticket = newOpenTicket();
        lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech1");

        assertThatThrownBy(() -> lifecycleService.assign(ticket, "manager1", UserRole.MANAGER, "tech2"))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThat(ticket.getAssigneeId()).isEqualTo("tech1");

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "student1", UserRole.REQUESTER))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);

        lifecycleService.transition(ticket, TicketStatus.IN_PROGRESS, "tech1", UserRole.TECHNICIAN);
        lifecycleService.transition(ticket, TicketStatus.RESOLVED, "tech1", UserRole.TECHNICIAN, "Resolved network driver issue");

        assertThatThrownBy(() -> lifecycleService.transition(ticket, TicketStatus.CLOSED, "tech1", UserRole.TECHNICIAN))
                .isInstanceOf(UnauthorizedTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }
}
