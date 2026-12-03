package edu.university.helpdesk.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public enum TicketPriority {
    LOW(Duration.ofHours(72), Optional.empty()),
    MEDIUM(Duration.ofHours(24), Optional.empty()),
    HIGH(Duration.ofHours(8), Optional.of(Duration.ofMinutes(60))),
    CRITICAL(Duration.ofHours(2), Optional.of(Duration.ZERO));

    private final Duration slaDuration;
    private final Optional<Duration> escalationGracePeriod;

    TicketPriority(Duration slaDuration, Optional<Duration> escalationGracePeriod) {
        this.slaDuration = slaDuration;
        this.escalationGracePeriod = escalationGracePeriod;
    }

    public Duration slaDuration() {
        return slaDuration;
    }

    /**
     * CR-01 Priority-Based Escalation Policy (SR-09 v1.1):
     * CRITICAL escalates immediately once strictly overdue ({@code now > slaDeadline});
     * HIGH escalates once overdue by at least 60 minutes ({@code now >= slaDeadline + 60m});
     * MEDIUM and LOW never auto-escalate.
     */
    public boolean isEscalated(Instant now, Instant slaDeadline) {
        if (!now.isAfter(slaDeadline)) {
            return false;
        }
        return escalationGracePeriod
                .map(grace -> !now.isBefore(slaDeadline.plus(grace)))
                .orElse(false);
    }
}
