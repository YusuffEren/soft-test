package edu.university.helpdesk.domain;

import java.time.Duration;
import java.time.Instant;

public enum TicketPriority {
    LOW(Duration.ofHours(72), null),
    MEDIUM(Duration.ofHours(24), null),
    HIGH(Duration.ofHours(8), Duration.ofMinutes(60)),
    CRITICAL(Duration.ofHours(2), Duration.ZERO);

    private final Duration slaDuration;
    private final Duration escalationGracePeriod;

    TicketPriority(Duration slaDuration, Duration escalationGracePeriod) {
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
        if (escalationGracePeriod == null || !now.isAfter(slaDeadline)) {
            return false;
        }
        if (escalationGracePeriod.isZero()) {
            return true;
        }
        return !now.isBefore(slaDeadline.plus(escalationGracePeriod));
    }
}
