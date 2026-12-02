# Fault Injection Experiment (`IT-21`)

* **Author:** Alper
* **Date:** 2026-12-02 (Week 4)
* **Goal:** Show that the automated test suite detects a realistic defect in a core business rule, and that removing the defect restores a green build.
* **Rule under test:** `SR-07` / `CONF-01` reopening limit. A ticket may be reopened only while `reopenCount < 2` (Decision Table rule R8 → `409 REOPEN_LIMIT_EXCEEDED`).
* **Baseline commit:** `169c098` on `feat/IT-21-integration-and-fault-injection` (72/72 tests green).

---

## 1. Method
1. **Isolated copy.** I created a separate working copy with `git worktree add --detach <scratch-dir> HEAD`, outside the repository folder. The fault was never committed and never touched the team's branch.
2. **Injected fault (one mutation).** An off-by-one boundary error in the reopen guard: `>=` became `>`. This lets a ticket be reopened a **third** time, which is the exact boundary that `CONF-01` was written to prevent.
3. **Run.** `.\mvnw.cmd -B clean verify` on the faulty copy, saving the output.
4. **Restore.** `git checkout -- src` in the same copy to remove the fault, then the same command again.
5. **Clean-up.** `git worktree remove --force <scratch-dir>`.

### Mutation Diff
```diff
--- a/src/main/java/edu/university/helpdesk/domain/TicketLifecycleService.java
+++ b/src/main/java/edu/university/helpdesk/domain/TicketLifecycleService.java
@@ -161,7 +161,7 @@ public class TicketLifecycleService {
     }

     private void ensureReopenLimitNotReached(Ticket ticket) {
-        if (ticket.getReopenCount() >= MAX_REOPEN_COUNT) {
+        if (ticket.getReopenCount() > MAX_REOPEN_COUNT) {
             throw new ReopenLimitExceededException(
                     "REOPEN_LIMIT_EXCEEDED: ticket has already been reopened " + MAX_REOPEN_COUNT + " times"
             );
```

---

## 2. Result With the Fault (build fails)
6 of 72 tests failed, across 4 test classes at 2 test levels:
* **Unit:** `TicketReopenLimitTest`, `TicketAuditTrailTest`, `TicketRehydrateTest`
* **REST/MockMvc:** `TicketApiTest`

```text
[ERROR] Tests run: 11, Failures: 1, Errors: 0, Skipped: 0, Time elapsed: 0.281 s <<< FAILURE! -- in edu.university.helpdesk.api.TicketApiTest
[ERROR] edu.university.helpdesk.api.TicketApiTest.thirdReopenReturns409ReopenLimitExceeded -- Time elapsed: 0.117 s <<< FAILURE!
java.lang.AssertionError: Status expected:<409> but was:<200>
[ERROR] Tests run: 7, Failures: 1, Errors: 0, Skipped: 0, Time elapsed: 0.053 s <<< FAILURE! -- in edu.university.helpdesk.domain.TicketAuditTrailTest
[ERROR] edu.university.helpdesk.domain.TicketAuditTrailTest.rejectedReopenBeyondLimitWritesNoAuditEntry -- Time elapsed: 0.015 s <<< FAILURE!
Expecting code to raise a throwable.
[ERROR] Tests run: 2, Failures: 1, Errors: 0, Skipped: 0, Time elapsed: 0.003 s <<< FAILURE! -- in edu.university.helpdesk.domain.TicketRehydrateTest
[ERROR] edu.university.helpdesk.domain.TicketRehydrateTest.rehydratedTicketKeepsEnforcingTheReopenLimit -- Time elapsed: 0.002 s <<< FAILURE!
Expecting code to raise a throwable.
[ERROR] Tests run: 7, Failures: 3, Errors: 0, Skipped: 0, Time elapsed: 0.009 s <<< FAILURE! -- in edu.university.helpdesk.domain.TicketReopenLimitTest
[ERROR] edu.university.helpdesk.domain.TicketReopenLimitTest.fullCycleAllowsExactlyTwoReopeningsThenRejectsThird -- Time elapsed: 0.001 s <<< FAILURE!
Expecting code to raise a throwable.
[ERROR] edu.university.helpdesk.domain.TicketReopenLimitTest.thirdReopenIsRejectedAndKeepsResolvedStateAndCount -- Time elapsed: 0.001 s <<< FAILURE!
Expecting code to raise a throwable.
[ERROR] edu.university.helpdesk.domain.TicketReopenLimitTest.managerOverrideStillRespectsReopenLimit -- Time elapsed: 0.001 s <<< FAILURE!
Expecting code to raise a throwable.
[ERROR] Tests run: 72, Failures: 6, Errors: 0, Skipped: 0
[ERROR] BUILD FAILURE
```

**Reading the failures:**
* `thirdReopenReturns409ReopenLimitExceeded`: the API accepted a third reopen (`200`) instead of rejecting it (`409`). A client-visible rule violation was caught at the HTTP boundary.
* `TicketReopenLimitTest` (3 failures): the boundary cases `reopenCount == 2` for the owner, for a full cycle, and for a `MANAGER` override all stopped throwing `ReopenLimitExceededException`.
* `rejectedReopenBeyondLimitWritesNoAuditEntry`: the faulty code would also have written an audit entry for the illegal transition (`SR-10`).
* The other 4 `TicketReopenLimitTest` cases still passed, as expected: the first reopen by the owner, the reopen by a `MANAGER`, the second reopen (`1 → 2`), and the non-owner rejection. The fault only affects the limit boundary, and only the tests at that boundary fail.

---

## 3. Result After Restoring the Fix (build passes)
```text
[INFO] Tests run: 72, Failures: 0, Errors: 0, Skipped: 0
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS
```
JaCoCo line coverage for `edu.university.helpdesk.domain` after the restored run: **240/243 lines (98.8%)**. This is above the `OR-02` gate of 80% that `verify` enforces.

---

## 4. Conclusions
* **The defect was caught at several levels.** An off-by-one mutation of a core business rule fails 6 independent tests in unit and REST tests. A single test deleted by mistake would therefore not hide this defect.
* **Boundary testing works.** The fault was caught because TDD #3 (`IT-16`) wrote explicit `reopenCount == 2` boundary tests. A suite that only tested "reopen works" would have stayed green.
* **CI would block the merge.** The same failure fails `mvnw clean verify` in GitHub Actions (`build-and-test`), so the defect could not reach `main` through a PR.
* **Limitation.** This was one manual mutation, not a full mutation-testing run. A tool such as PIT could measure mutation score across all rules, which is a possible Week 5 improvement.
* **Environment.** Local OpenJDK 24.0.1, compiled with `--release 21`. CI runs on JDK 21.
