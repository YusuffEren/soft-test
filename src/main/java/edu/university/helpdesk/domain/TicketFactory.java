package edu.university.helpdesk.domain;

import java.time.Clock;

public class TicketFactory {
    private final Clock clock;

    public TicketFactory(Clock clock) {
        this.clock = clock;
    }

    public Ticket create(
            String title,
            String description,
            TicketCategory category,
            TicketPriority priority,
            String requesterId
    ) {
        throw new UnsupportedOperationException("Ticket creation not yet implemented");
    }
}
