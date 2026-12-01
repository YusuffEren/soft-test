package edu.university.helpdesk.domain;

import java.time.Instant;

public record SlaEvaluation(
        Instant slaDeadline,
        boolean overdue,
        long remainingOrOverdueMinutes
) {
    public static SlaEvaluation stopped(Instant slaDeadline) {
        return new SlaEvaluation(slaDeadline, false, 0L);
    }
}
