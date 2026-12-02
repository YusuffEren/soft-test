package edu.university.helpdesk.domain;

import java.time.Instant;

public record SlaEvaluation(
        Instant slaDeadline,
        boolean overdue,
        boolean escalated,
        long remainingOrOverdueMinutes
) {
    public static SlaEvaluation stopped(Instant slaDeadline) {
        return new SlaEvaluation(slaDeadline, false, false, 0L);
    }
}
