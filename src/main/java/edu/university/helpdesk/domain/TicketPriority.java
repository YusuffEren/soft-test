package edu.university.helpdesk.domain;

import java.time.Duration;

public enum TicketPriority {
    LOW(Duration.ofHours(72)),
    MEDIUM(Duration.ofHours(24)),
    HIGH(Duration.ofHours(8)),
    CRITICAL(Duration.ofHours(2));

    private final Duration slaDuration;

    TicketPriority(Duration slaDuration) {
        this.slaDuration = slaDuration;
    }

    public Duration slaDuration() {
        return slaDuration;
    }
}
