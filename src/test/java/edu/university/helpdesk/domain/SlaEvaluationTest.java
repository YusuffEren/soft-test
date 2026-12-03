package edu.university.helpdesk.domain;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TDD Cycle #4 (IT-19) — SLA Deadline Evaluation (SR-08, SR-09, NFR-02, AC-19.1, AC-19.2).
 */
class SlaEvaluationTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant CRITICAL_DEADLINE = Instant.parse("2026-12-01T12:00:00Z");

    private Ticket criticalTicketInStatus(TicketStatus status) {
        return new Ticket(
                UUID.randomUUID(),
                "Campus core router outage",
                "Core switch in Engineering Building stopped forwarding traffic",
                TicketCategory.NETWORK,
                TicketPriority.CRITICAL,
                "student1",
                status,
                0,
                CREATED_AT,
                CRITICAL_DEADLINE
        );
    }

    @Test
    void activeTicketBeforeDeadlineIsNotOverdueWithPositiveRemainingMinutes() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T11:15:00Z"), ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(clock);

        SlaEvaluation result = service.evaluate(criticalTicketInStatus(TicketStatus.IN_PROGRESS));

        assertThat(result.slaDeadline()).isEqualTo(CRITICAL_DEADLINE);
        assertThat(result.overdue()).isFalse();
        assertThat(result.remainingOrOverdueMinutes()).isEqualTo(45L);
    }

    @Test
    void activeTicketAtExactDeadlineBoundaryIsStillOnTime() {
        // AC-19.1 + PR #9 review: now == slaDeadline -> overdue = false and escalated = false
        Clock criticalClock = Clock.fixed(CRITICAL_DEADLINE, ZoneOffset.UTC);
        SlaEvaluation criticalAtDeadline = new SlaEvaluationService(criticalClock)
                .evaluate(criticalTicketInStatus(TicketStatus.IN_PROGRESS));

        assertThat(criticalAtDeadline.overdue()).isFalse();
        assertThat(criticalAtDeadline.escalated()).isFalse();
        assertThat(criticalAtDeadline.remainingOrOverdueMinutes()).isZero();

        Instant highDeadline = CREATED_AT.plus(TicketPriority.HIGH.slaDuration());
        SlaEvaluation highAtDeadline = new SlaEvaluationService(Clock.fixed(highDeadline, ZoneOffset.UTC))
                .evaluate(ticketWithPriority(TicketPriority.HIGH, TicketStatus.IN_PROGRESS));

        assertThat(highAtDeadline.overdue()).isFalse();
        assertThat(highAtDeadline.escalated()).isFalse();
    }

    @Test
    void activeTicketOneSecondPastDeadlineIsOverdue() {
        // AC-19.2: now > slaDeadline by 1 second -> overdue = true
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:00:01Z"), ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(clock);

        SlaEvaluation result = service.evaluate(criticalTicketInStatus(TicketStatus.IN_PROGRESS));

        assertThat(result.overdue()).isTrue();
    }

    @Test
    void activeTicketOneMillisecondPastDeadlineIsOverdue() {
        // Form-Based Spec #2 boundary: 1 ms after deadline
        Clock clock = Clock.fixed(CRITICAL_DEADLINE.plusMillis(1), ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(clock);

        SlaEvaluation result = service.evaluate(criticalTicketInStatus(TicketStatus.OPEN));

        assertThat(result.overdue()).isTrue();
    }

    @Test
    void activeTicketFortyFiveMinutesPastDeadlineReportsNegativeMinutes() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T12:45:00Z"), ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(clock);

        SlaEvaluation result = service.evaluate(criticalTicketInStatus(TicketStatus.REOPENED));

        assertThat(result.overdue()).isTrue();
        assertThat(result.remainingOrOverdueMinutes()).isEqualTo(-45L);
    }

    @Test
    void resolvedAndClosedTicketsStopSlaClockEvenPastDeadline() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(clock);

        SlaEvaluation resolved = service.evaluate(criticalTicketInStatus(TicketStatus.RESOLVED));
        SlaEvaluation closed = service.evaluate(criticalTicketInStatus(TicketStatus.CLOSED));

        assertThat(resolved.overdue()).isFalse();
        assertThat(resolved.remainingOrOverdueMinutes()).isZero();
        assertThat(closed.overdue()).isFalse();
        assertThat(closed.remainingOrOverdueMinutes()).isZero();
    }

    @Test
    void rejectsNullTicketWithIllegalArgumentException() {
        Clock clock = Clock.fixed(CREATED_AT, ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(clock);

        assertThatThrownBy(() -> service.evaluate(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ticket");
    }

    // --- CR-01 Priority-Based Escalation Policy (SR-09 v1.1) ---

    private Ticket ticketWithPriority(TicketPriority priority, TicketStatus status) {
        return new Ticket(
                UUID.randomUUID(),
                "Classroom network drop",
                "Switch port drops packets during morning lecture",
                TicketCategory.NETWORK,
                priority,
                "student1",
                status,
                0,
                CREATED_AT,
                CREATED_AT.plus(priority.slaDuration())
        );
    }

    @Test
    void criticalTicketEscalatesImmediatelyWhenStrictlyOverdue() {
        Clock clock = Clock.fixed(CRITICAL_DEADLINE.plusMillis(1), ZoneOffset.UTC);
        SlaEvaluation result = new SlaEvaluationService(clock).evaluate(ticketWithPriority(TicketPriority.CRITICAL, TicketStatus.IN_PROGRESS));

        assertThat(result.overdue()).isTrue();
        assertThat(result.escalated()).isTrue();
    }

    @Test
    void highPriorityTicketDoesNotEscalateBefore60MinutesOverdueAndEscalatesAt60Minutes() {
        Instant highDeadline = CREATED_AT.plus(TicketPriority.HIGH.slaDuration()); // 18:00:00Z
        Ticket ticket = ticketWithPriority(TicketPriority.HIGH, TicketStatus.IN_PROGRESS);

        // 59m 59s overdue -> overdue = true, escalated = false
        SlaEvaluation beforeThreshold = new SlaEvaluationService(
                Clock.fixed(highDeadline.plusSeconds(59 * 60 + 59), ZoneOffset.UTC)
        ).evaluate(ticket);
        assertThat(beforeThreshold.overdue()).isTrue();
        assertThat(beforeThreshold.escalated()).isFalse();

        // Exact 60m 00s overdue -> overdue = true, escalated = true
        SlaEvaluation atThreshold = new SlaEvaluationService(
                Clock.fixed(highDeadline.plusSeconds(60 * 60), ZoneOffset.UTC)
        ).evaluate(ticket);
        assertThat(atThreshold.overdue()).isTrue();
        assertThat(atThreshold.escalated()).isTrue();
    }

    @Test
    void mediumAndLowPriorityTicketsNeverAutoEscalateEvenWhenOverdue() {
        Clock farFutureClock = Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(farFutureClock);

        SlaEvaluation medium = service.evaluate(ticketWithPriority(TicketPriority.MEDIUM, TicketStatus.OPEN));
        SlaEvaluation low = service.evaluate(ticketWithPriority(TicketPriority.LOW, TicketStatus.OPEN));

        assertThat(medium.overdue()).isTrue();
        assertThat(medium.escalated()).isFalse();
        assertThat(low.overdue()).isTrue();
        assertThat(low.escalated()).isFalse();
    }

    @Test
    void resolvedAndClosedCriticalTicketsAreNeverEscalated() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneOffset.UTC);
        SlaEvaluationService service = new SlaEvaluationService(clock);

        assertThat(service.evaluate(ticketWithPriority(TicketPriority.CRITICAL, TicketStatus.RESOLVED)).escalated()).isFalse();
        assertThat(service.evaluate(ticketWithPriority(TicketPriority.CRITICAL, TicketStatus.CLOSED)).escalated()).isFalse();
    }
}
