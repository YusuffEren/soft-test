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
        throw new UnsupportedOperationException("Ticket lifecycle transitions not yet implemented");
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
        throw new UnsupportedOperationException("Ticket lifecycle transitions not yet implemented");
    }
}
