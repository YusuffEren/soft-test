package edu.university.helpdesk.domain;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class TicketLifecycleService {

    public static final int MIN_RESOLUTION_NOTE_LENGTH = 10;
    public static final int MAX_REOPEN_COUNT = 2;

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS = Map.of(
            TicketStatus.OPEN, EnumSet.of(TicketStatus.ASSIGNED),
            TicketStatus.ASSIGNED, EnumSet.of(TicketStatus.IN_PROGRESS),
            TicketStatus.IN_PROGRESS, EnumSet.of(TicketStatus.RESOLVED),
            TicketStatus.RESOLVED, EnumSet.of(TicketStatus.CLOSED, TicketStatus.REOPENED),
            TicketStatus.REOPENED, EnumSet.of(TicketStatus.IN_PROGRESS),
            TicketStatus.CLOSED, EnumSet.noneOf(TicketStatus.class)
    );

    private final Clock clock;
    private final AuditTrail auditTrail;

    public TicketLifecycleService() {
        this(Clock.systemUTC());
    }

    public TicketLifecycleService(Clock clock) {
        this(clock, new InMemoryAuditTrail());
    }

    public TicketLifecycleService(Clock clock, AuditTrail auditTrail) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.auditTrail = Objects.requireNonNull(auditTrail, "auditTrail must not be null");
    }

    public Ticket assign(Ticket ticket, String actorId, UserRole actorRole, String assigneeId) {
        Objects.requireNonNull(ticket, "ticket must not be null");
        Objects.requireNonNull(actorRole, "actorRole must not be null");

        ensureValidTransition(ticket.getStatus(), TicketStatus.ASSIGNED);
        if (actorRole != UserRole.MANAGER) {
            throw new UnauthorizedTransitionException("Only MANAGER can assign OPEN tickets");
        }
        String normalizedAssignee = requireNonBlankAssignee(assigneeId);

        TicketStatus fromStatus = ticket.getStatus();
        ticket.assignTo(normalizedAssignee);
        recordTransition(ticket, fromStatus, TicketStatus.ASSIGNED, actorId, actorRole, clock.instant(),
                "Assigned to " + normalizedAssignee);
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

        if (targetStatus == TicketStatus.ASSIGNED) {
            throw new InvalidStateTransitionException(
                    "Use assign(...) with an assigneeId to transition to ASSIGNED"
            );
        }

        ensureValidTransition(ticket.getStatus(), targetStatus);
        ensureAuthorized(ticket, targetStatus, actorId, actorRole);

        TicketStatus fromStatus = ticket.getStatus();
        Instant now = clock.instant();
        String auditNote;

        switch (targetStatus) {
            case RESOLVED -> {
                auditNote = requireValidResolutionNote(note);
                ticket.markResolved(auditNote, now);
            }
            case REOPENED -> {
                ensureReopenLimitNotReached(ticket);
                auditNote = normalizeOptionalNote(note);
                ticket.markReopened();
            }
            default -> {
                auditNote = normalizeOptionalNote(note);
                ticket.updateStatus(targetStatus);
            }
        }

        recordTransition(ticket, fromStatus, targetStatus, actorId, actorRole, now, auditNote);
        return ticket;
    }

    /**
     * Appends the SR-10 audit entry. Called only after every guard has passed and the ticket has been
     * mutated, so rejected attempts never leave an entry (Form-Based Spec #1: "no state change").
     */
    private void recordTransition(
            Ticket ticket,
            TicketStatus fromStatus,
            TicketStatus toStatus,
            String actorId,
            UserRole actorRole,
            Instant at,
            String note
    ) {
        auditTrail.append(new AuditEntry(ticket.getId(), fromStatus, toStatus, actorId, actorRole, at, note));
    }

    private String normalizeOptionalNote(String note) {
        InputLimits.requireMaxLength(note, "Note", InputLimits.MAX_NOTE_LENGTH);
        return note == null || note.isBlank() ? null : note.trim();
    }

    private void ensureValidTransition(TicketStatus currentStatus, TicketStatus targetStatus) {
        Set<TicketStatus> allowedTargets = ALLOWED_TRANSITIONS.getOrDefault(
                currentStatus,
                EnumSet.noneOf(TicketStatus.class)
        );
        if (!allowedTargets.contains(targetStatus)) {
            throw new InvalidStateTransitionException(
                    "Invalid state transition from " + currentStatus + " to " + targetStatus
            );
        }
    }

    private void ensureAuthorized(Ticket ticket, TicketStatus targetStatus, String actorId, UserRole actorRole) {
        if (actorRole == UserRole.MANAGER) {
            return;
        }

        switch (targetStatus) {
            case IN_PROGRESS, RESOLVED -> {
                if (actorRole != UserRole.TECHNICIAN || !Objects.equals(actorId, ticket.getAssigneeId())) {
                    throw new UnauthorizedTransitionException(
                            "Only the assigned TECHNICIAN or MANAGER can transition ticket to " + targetStatus
                    );
                }
            }
            case CLOSED, REOPENED -> {
                if (actorRole != UserRole.REQUESTER || !Objects.equals(actorId, ticket.getRequesterId())) {
                    throw new UnauthorizedTransitionException(
                            "Only the ticket owner REQUESTER or MANAGER can transition ticket to " + targetStatus
                    );
                }
            }
            default -> throw new UnauthorizedTransitionException(
                    actorRole + " is not authorized to transition ticket to " + targetStatus
            );
        }
    }

    private void ensureReopenLimitNotReached(Ticket ticket) {
        if (ticket.getReopenCount() >= MAX_REOPEN_COUNT) {
            throw new ReopenLimitExceededException(
                    "REOPEN_LIMIT_EXCEEDED: ticket has already been reopened " + MAX_REOPEN_COUNT + " times"
            );
        }
    }

    private String requireValidResolutionNote(String note) {
        if (note == null || note.isBlank() || note.trim().length() < MIN_RESOLUTION_NOTE_LENGTH) {
            throw new ResolutionNoteRequiredException(
                    "Resolution note must be non-blank and at least " + MIN_RESOLUTION_NOTE_LENGTH + " characters"
            );
        }
        InputLimits.requireMaxLength(note, "Resolution note", InputLimits.MAX_NOTE_LENGTH);
        return note.trim();
    }

    private String requireNonBlankAssignee(String assigneeId) {
        if (assigneeId == null || assigneeId.isBlank()) {
            throw new TicketValidationException("Ticket assignee is required");
        }
        InputLimits.requireMaxLength(assigneeId, "Ticket assignee", InputLimits.MAX_USER_ID_LENGTH);
        return assigneeId.trim();
    }
}
