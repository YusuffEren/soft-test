package edu.university.helpdesk.domain;

import java.time.Clock;
import java.util.Objects;

public class SlaEvaluationService {
    private final Clock clock;

    public SlaEvaluationService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public SlaEvaluation evaluate(Ticket ticket) {
        throw new UnsupportedOperationException("SLA evaluation not yet implemented");
    }
}
