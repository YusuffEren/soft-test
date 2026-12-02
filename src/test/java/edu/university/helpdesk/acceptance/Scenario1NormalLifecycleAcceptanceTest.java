package edu.university.helpdesk.acceptance;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Scenario 1 — Normal ticket lifecycle with the resolution-note exception (UR-01..UR-03, SR-01..SR-06, SR-10).
 */
class Scenario1NormalLifecycleAcceptanceTest extends AcceptanceTestBase {

    @Test
    void studentTicketIsAssignedStartedResolvedAndClosedWithFullAuditTrail() {
        // 1–2. student1 submits T-1 (HARDWARE, HIGH) → OPEN, reopenCount 0, slaDeadline = createdAt + 8h
        String t1 = createTicket("Projector HDMI port dead in B-204", "HARDWARE", "HIGH", "student1");
        var created = get("/api/tickets/" + t1);
        assertThat((String) read(created, "$.status")).isEqualTo("OPEN");
        assertThat((Integer) read(created, "$.reopenCount")).isZero();
        assertThat((String) read(created, "$.slaDeadline")).isEqualTo("2026-12-01T18:00:00Z");

        // 3. mgr1 assigns T-1 to tech1
        assertThat(changeStatus(t1, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"").getStatusCode().value()).isEqualTo(200);
        // 4. tech1 starts work
        assertThat(changeStatus(t1, "IN_PROGRESS", "tech1", "TECHNICIAN", null).getStatusCode().value()).isEqualTo(200);

        // Exception flow at step 5: a 4-character note is rejected, T-1 stays IN_PROGRESS
        var shortNote = changeStatus(t1, "RESOLVED", "tech1", "TECHNICIAN", "\"note\":\"done\"");
        assertThat(shortNote.getStatusCode().value()).isEqualTo(400);
        assertThat((String) read(shortNote, "$.code")).isEqualTo("RESOLUTION_NOTE_REQUIRED");
        assertThat((String) read(get("/api/tickets/" + t1), "$.status")).isEqualTo("IN_PROGRESS");

        // 5. tech1 resolves with a proper note
        clock.set(START.plusSeconds(3600));
        var resolved = changeStatus(t1, "RESOLVED", "tech1", "TECHNICIAN",
                "\"note\":\"Replaced damaged HDMI cable and verified signal\"");
        assertThat(resolved.getStatusCode().value()).isEqualTo(200);
        assertThat((String) read(resolved, "$.resolvedAt")).isEqualTo("2026-12-01T11:00:00Z");

        // 6. student1 confirms the fix and closes T-1
        assertThat(changeStatus(t1, "CLOSED", "student1", "REQUESTER", null).getStatusCode().value()).isEqualTo(200);

        // Final state: CLOSED, not overdue, persisted with the full audit trail (one entry per successful step)
        var finalState = get("/api/tickets/" + t1);
        assertThat((String) read(finalState, "$.status")).isEqualTo("CLOSED");
        assertThat((Boolean) read(finalState, "$.overdue")).isFalse();
        assertThat((String) read(finalState, "$.resolutionNote")).isEqualTo("Replaced damaged HDMI cable and verified signal");

        assertThat(auditFor(t1))
                .extracting(entry -> entry.fromStatus() + "→" + entry.toStatus() + " by " + entry.actorId())
                .containsExactly(
                        "OPEN→ASSIGNED by mgr1",
                        "ASSIGNED→IN_PROGRESS by tech1",
                        "IN_PROGRESS→RESOLVED by tech1",
                        "RESOLVED→CLOSED by student1");
    }
}
