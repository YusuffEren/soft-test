package edu.university.helpdesk.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public class SlaEvaluationService {
    private final Clock clock;

    public SlaEvaluationService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public SlaEvaluation evaluate(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("ticket must not be null");
        }
        Instant deadline = ticket.getSlaDeadline();
        if (ticket.getStatus().isSlaStopped()) {
            return SlaEvaluation.stopped(deadline);
        }
        Instant now = clock.instant();
        boolean overdue = now.isAfter(deadline);
        boolean escalated = ticket.getPriority().isEscalated(now, deadline);
        long minutes = Duration.between(now, deadline).toMinutes();
        return new SlaEvaluation(deadline, overdue, escalated, minutes);
    }
}
