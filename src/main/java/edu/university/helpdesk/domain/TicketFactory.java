package edu.university.helpdesk.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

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
        if (title == null || title.trim().length() < 3 || title.trim().length() > 120) {
            throw new TicketValidationException("Ticket title must be between 3 and 120 characters");
        }
        if (description == null || description.trim().length() < 10 || description.trim().length() > 1000) {
            throw new TicketValidationException("Ticket description must be between 10 and 1000 characters");
        }
        if (category == null) {
            throw new TicketValidationException("Ticket category is required");
        }
        if (priority == null) {
            throw new TicketValidationException("Ticket priority is required");
        }
        if (requesterId == null || requesterId.isBlank()) {
            throw new TicketValidationException("Ticket requester is required");
        }

        Instant createdAt = clock.instant();
        Duration slaDuration = switch (priority) {
            case CRITICAL -> Duration.ofHours(2);
            case HIGH -> Duration.ofHours(8);
            case MEDIUM -> Duration.ofHours(24);
            case LOW -> Duration.ofHours(72);
        };

        return new Ticket(
                UUID.randomUUID(),
                title.trim(),
                description.trim(),
                category,
                priority,
                requesterId.trim(),
                TicketStatus.OPEN,
                0,
                createdAt,
                createdAt.plus(slaDuration)
        );
    }
}
