package edu.university.helpdesk.domain;

import java.time.Clock;
import java.util.Objects;

public class TicketLifecycleService {

    private final Clock clock;

    public TicketLifecycleService() {
        this(Clock.systemUTC());
    }

    public TicketLifecycleService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public Ticket assign(Ticket ticket, String actorId, UserRole actorRole, String assigneeId) {
        Objects.requireNonNull(ticket, "ticket must not be null");
        Objects.requireNonNull(actorRole, "actorRole must not be null");

        if (ticket.getStatus() != TicketStatus.OPEN) {
            throw new InvalidStateTransitionException(
                    "Cannot assign ticket from status " + ticket.getStatus() + " to ASSIGNED"
            );
        }
        if (actorRole != UserRole.MANAGER) {
            throw new UnauthorizedTransitionException("Only MANAGER can assign OPEN tickets");
        }
        if (assigneeId == null || assigneeId.isBlank()) {
            throw new TicketValidationException("Ticket assignee is required");
        }

        ticket.assignTo(assigneeId.trim());
        return ticket;
    }

    public Ticket transition(Ticket ticket, TicketStatus targetStatus, String actorId, UserRole actorRole) {
        return transition(ticket, targetStatus, actorId, actorRole, null);
    }

    public Ticket transition(
            Ticket ticket,
            TicketStatus targetStatus,
            String actorId,
            UserRole actorRole,
            String note
    ) {
        Objects.requireNonNull(ticket, "ticket must not be null");
        Objects.requireNonNull(targetStatus, "targetStatus must not be null");
        Objects.requireNonNull(actorRole, "actorRole must not be null");

        TicketStatus currentStatus = ticket.getStatus();

        boolean allowed = (currentStatus == TicketStatus.ASSIGNED && targetStatus == TicketStatus.IN_PROGRESS)
                || (currentStatus == TicketStatus.IN_PROGRESS && targetStatus == TicketStatus.RESOLVED)
                || (currentStatus == TicketStatus.RESOLVED && targetStatus == TicketStatus.CLOSED)
                || (currentStatus == TicketStatus.RESOLVED && targetStatus == TicketStatus.REOPENED)
                || (currentStatus == TicketStatus.REOPENED && targetStatus == TicketStatus.IN_PROGRESS);

        if (!allowed) {
            throw new InvalidStateTransitionException(
                    "Invalid state transition from " + currentStatus + " to " + targetStatus
            );
        }

        if (targetStatus == TicketStatus.IN_PROGRESS || targetStatus == TicketStatus.RESOLVED) {
            if (actorRole == UserRole.TECHNICIAN) {
                if (actorId == null || !actorId.equals(ticket.getAssigneeId())) {
                    throw new UnauthorizedTransitionException(
                            "Technician can only transition tickets assigned to them"
                    );
                }
            } else if (actorRole != UserRole.MANAGER) {
                throw new UnauthorizedTransitionException(
                        actorRole + " is not authorized to transition ticket to " + targetStatus
                );
            }
        } else if (targetStatus == TicketStatus.CLOSED || targetStatus == TicketStatus.REOPENED) {
            if (actorRole == UserRole.REQUESTER) {
                if (actorId == null || !actorId.equals(ticket.getRequesterId())) {
                    throw new UnauthorizedTransitionException(
                            "Requester can only transition their own tickets"
                    );
                }
            } else if (actorRole != UserRole.MANAGER) {
                throw new UnauthorizedTransitionException(
                        actorRole + " is not authorized to transition ticket to " + targetStatus
                );
            }
        }

        if (targetStatus == TicketStatus.RESOLVED) {
            if (note == null || note.isBlank() || note.trim().length() < 10) {
                throw new TicketValidationException(
                        "Resolution note must be non-blank and at least 10 characters"
                );
            }
            ticket.markResolved(note.trim(), clock.instant());
            return ticket;
        }

        ticket.updateStatus(targetStatus);
        return ticket;
    }
}
