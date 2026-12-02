package edu.university.helpdesk.acceptance;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Scenario 2 — Unauthorized transition and invalid state jump (UR-03, SR-04, SR-05, NFR-03).
 */
class Scenario2UnauthorizedAndInvalidTransitionAcceptanceTest extends AcceptanceTestBase {

    @Test
    void invalidJumpAndUnauthorizedActorsAreRejectedWithZeroStateMutations() {
        String t2 = createTicket("Campus Wi-Fi drops in library", "NETWORK", "CRITICAL", "student1");

        // 1. student1 tries OPEN → CLOSED: 409 INVALID_STATE_TRANSITION, T-2 stays OPEN
        var jump = changeStatus(t2, "CLOSED", "student1", "REQUESTER", null);
        assertThat(jump.getStatusCode().value()).isEqualTo(409);
        assertThat((String) read(jump, "$.code")).isEqualTo("INVALID_STATE_TRANSITION");
        assertThat((String) read(get("/api/tickets/" + t2), "$.status")).isEqualTo("OPEN");

        // 2. tech2 tries to assign T-2 to themselves: 403 UNAUTHORIZED_TRANSITION, T-2 stays OPEN
        var selfAssign = changeStatus(t2, "ASSIGNED", "tech2", "TECHNICIAN", "\"assigneeId\":\"tech2\"");
        assertThat(selfAssign.getStatusCode().value()).isEqualTo(403);
        assertThat((String) read(selfAssign, "$.code")).isEqualTo("UNAUTHORIZED_TRANSITION");
        assertThat((String) read(get("/api/tickets/" + t2), "$.status")).isEqualTo("OPEN");

        // 3. mgr1 assigns T-2 to tech1
        assertThat(changeStatus(t2, "ASSIGNED", "mgr1", "MANAGER", "\"assigneeId\":\"tech1\"").getStatusCode().value())
                .isEqualTo(200);

        // 4. tech2 (not the assignee) tries ASSIGNED → IN_PROGRESS: 403, T-2 stays ASSIGNED to tech1
        var otherTech = changeStatus(t2, "IN_PROGRESS", "tech2", "TECHNICIAN", null);
        assertThat(otherTech.getStatusCode().value()).isEqualTo(403);
        assertThat((String) read(otherTech, "$.code")).isEqualTo("UNAUTHORIZED_TRANSITION");

        // Final state: ASSIGNED to tech1, and the only stored transition is mgr1's assignment
        var finalState = get("/api/tickets/" + t2);
        assertThat((String) read(finalState, "$.status")).isEqualTo("ASSIGNED");
        assertThat((String) read(finalState, "$.assigneeId")).isEqualTo("tech1");
        assertThat(auditFor(t2))
                .extracting(entry -> entry.fromStatus() + "→" + entry.toStatus() + " by " + entry.actorId())
                .containsExactly("OPEN→ASSIGNED by mgr1");
    }
}
