package edu.university.helpdesk.domain;

import java.time.Instant;

public record SlaEvaluation(
        Instant slaDeadline,
        boolean overdue,
        long remainingOrOverdueMinutes
) {
}
