package edu.university.helpdesk.domain;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class TicketFactory {
    public static final int MIN_TITLE_LENGTH = 3;
    public static final int MAX_TITLE_LENGTH = 120;
    public static final int MIN_DESCRIPTION_LENGTH = 10;
    public static final int MAX_DESCRIPTION_LENGTH = 1000;

    private final Clock clock;

    public TicketFactory(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public Ticket create(
            String title,
            String description,
            TicketCategory category,
            TicketPriority priority,
            String requesterId
    ) {
        String normalizedTitle = requireLengthInRange(title, "title", MIN_TITLE_LENGTH, MAX_TITLE_LENGTH);
        String normalizedDescription = requireLengthInRange(
                description, "description", MIN_DESCRIPTION_LENGTH, MAX_DESCRIPTION_LENGTH
        );
        TicketCategory validCategory = requireNonNull(category, "category");
        TicketPriority validPriority = requireNonNull(priority, "priority");
        String normalizedRequester = InputLimits.requireMaxLength(
                requireNonBlank(requesterId, "requester"), "Ticket requester", InputLimits.MAX_USER_ID_LENGTH
        );

        Instant createdAt = clock.instant();
        Instant slaDeadline = createdAt.plus(validPriority.slaDuration());

        return new Ticket(
                UUID.randomUUID(),
                normalizedTitle,
                normalizedDescription,
                validCategory,
                validPriority,
                normalizedRequester,
                TicketStatus.OPEN,
                0,
                createdAt,
                slaDeadline
        );
    }

    private String requireLengthInRange(String value, String fieldName, int min, int max) {
        if (value == null) {
            throw new TicketValidationException("Ticket " + fieldName + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new TicketValidationException(
                    "Ticket " + fieldName + " must be between " + min + " and " + max + " characters"
            );
        }
        return trimmed;
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new TicketValidationException("Ticket " + fieldName + " is required");
        }
        return value.trim();
    }

    private <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new TicketValidationException("Ticket " + fieldName + " is required");
        }
        return value;
    }
}
