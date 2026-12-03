# Individual Task Guide — Alper

**Role Focus:** Requirements Engineering, Business Rules, Integration & Coverage QA  
**Current Turn Status:** ✅ Rotation 4 done (PR #12 merged, PR #13 open for Buğra). `NFR-04` trial done (`DEF-04` fixed). Still open: Independent Review, `CONF-03`

---

## 0. Rotation 4 — What You Must Do Right Now (Week 5–6)
- [x] **Step 1 — Review & Merge Yusuf's PR #12 (`feat/IT-23-cr02-defects-and-evidence`):**
  1. Review `docs/change-log.md` (`CR-02`), `docs/defect-log.md` (`DEF-01..03`), `docs/client-acceptance.md`, `docs/evidence-index.md`, and `docs/07-final-report.md`.
  2. Verify CI is **GREEN** and merge using **"Create a merge commit"**.
- [ ] **Step 2 — Alper's Final Week 5–6 Deliverables (`feat/IT-24-setup-trial-and-pi2`):**
  1. **Independent Setup Trial (`NFR-04` ≤ 15 min):** Follow `docs/setup-guide.md` on a clean run (including Windows PowerShell commands if on Windows), time the clone → start → create & resolve 1 ticket workflow, record your real timing & any guide fixes in `docs/setup-guide.md` §7 and update `docs/client-acceptance.md` (`NFR-04`).
  2. **Process Improvement #2 (`docs/kanban-flow-metrics.md` §5):** Document the second before-and-after process improvement (e.g., adding CI guard against silently skipped Docker tests / `DEF-03` or reducing stacked PR size / review turnaround across Rotations 2–4).
  3. **Independent Requirements Review & `CONF-03` (`docs/srs.md` §9.1 & §10, closing `R-10`):** Record real independent review findings (instructor or peer team) and `CONF-03` decision; update `docs/srs.md` for `CR-02`.
  4. **Responsible AI Usage & Dependency/License Log:** Add `docs/ai-and-dependencies-log.md` and link it in `docs/evidence-index.md`.
  5. Open PR #13 and hand off to **Buğra** for the final `NFR-01` benchmark, Rollback/Recovery Rehearsal, and `v1.0.0` release tag.

---

## 0a. Rotation 3 — Completed (PR #10 Merged)
- [x] **Step 1 — Reviewed & merged PR #7 (`IT-09`, Buğra) and PR #9 (`CR-01`, Yusuf)** with merge commits.
- [x] **Step 2 — `feat/IT-21-integration-and-fault-injection`:**
  1. **Persistence + 4 integration tests (`SR-10`):** JPA adapters (`persistence` package) on embedded H2, transactional status changes, and `@Version` optimistic locking. Tests: `TicketPersistenceIntegrationTest` (3) and `TicketRestartPersistenceTest` (1). Result: 72/72 tests, domain line coverage 98.8%.
  2. **Fault injection:** `docs/testing/fault-injection.md`. The `SR-07` boundary `>=` → `>` was caught by 6 tests; the restored run is green.
  3. **SRS v1.1** reflecting `CR-01`, with `OI-06` logged. The class diagram is updated to v1.1.
  4. Pushed the branch, opened PR #10, and requested **Buğra** as reviewer.
- [ ] **Still open for Alper:**
  * **Independent Requirements Review** (`docs/srs.md` §10, `R-10`): arrange it with the instructor or a peer team and record the real findings.
  * **`CONF-03`**: get the team or simulated-client decision and record it in `docs/srs.md` §9.1.

---

## 0b. Rotation 2 — Completed
- [x] Rotation 1 Complete: Reviewed PR #1 (`IT-10`) and merged PR #2 (`IT-13` TDD #2).
- [x] **Step 1 — Reviewed & merged Yusuf's PR #4 (`feat/IT-19-sla-deadline`)** with a merge commit (no squash). The review points are logged as `OI-01..OI-03` in `docs/srs.md` §9.2: minutes truncation, `HIGH`/`LOW` SLA test coverage, and breach information for tickets resolved late.
- [x] **Step 2 — `IT-14` & TDD #5 on `feat/IT-14-srs-and-integration`:**
  1. `docs/uml/class-diagram.md`: Core Domain Class Diagram (Mermaid, members taken from the source).
  2. `docs/srs.md`: SRS v1.0 (Sommerville Ch. 4 structure) with a traceability matrix, `CONF-03`, open issues, and the Independent Review log (**pending**).
  3. **TDD #5 Audit Trail (`SR-10` recording half):** RED `acd749f` → GREEN `5496e4d` → REFACTOR `26662de`. Evidence is in `docs/tdd/tdd-05-audit-trail.md` (41/41 tests, domain line coverage 98.0%).
  4. Pushed the branch, opened PR #5, and requested **Buğra** as reviewer.
- [ ] **Still open for Alper:**
  * Arrange the Independent Requirements Review (instructor or peer team) and record its real findings in `docs/srs.md` §10.
  * Get `CONF-03` (should rejected attempts be audited?) confirmed by the team and the simulated client.

---

## 1. Completed Rotation 1 Reference (Done)

### Step 1 — Review & Merge Yusuf's Pull Request (`IT-10`)
1. Go to GitHub Pull Requests: https://github.com/YusuffEren/soft-test/pulls
2. Open Yusuf's PR: **`IT-10: Ticket creation & validation rules (SR-01, SR-02, SR-08)`** (`feat/IT-10-ticket-validation`).
3. Verify that GitHub Actions CI is **GREEN**.
4. Leave at least **1–2 substantive review comments** (check boundary conditions, error messages, test assertions, or `TicketPriority.slaDuration()`).
5. Approve and merge using **"Create a merge commit"** *(Do NOT squash, so the `RED` commit `6fec117` stays visible in Git history for TDD grading!)*.

---

### Step 2 — Pull Latest `main` and Create Your Feature Branch
```bash
git clone https://github.com/YusuffEren/soft-test.git   # (if not cloned yet)
cd soft-test
git checkout main
git pull origin main
git checkout -b feat/IT-13-state-machine
```

Verify your local build works (requires Java 21+):
```bash
# Windows PowerShell
.\mvnw.cmd clean verify

# macOS / Linux
./mvnw clean verify
```

---

### Step 3 — Execute TDD Cycle #2 (`IT-13`: State Transition Machine & Role Permissions)
**Requirements to implement:** `SR-03`, `SR-04`, `SR-05`, `SR-06` (see `docs/03-requirements-baseline.md` and `docs/04-specifications-and-decision-table.md`).

Follow strict **Red → Green → Refactor** commits:
1. **RED Commit:**
   * Add `UserRole` enum (`REQUESTER`, `TECHNICIAN`, `MANAGER`), `UnauthorizedTransitionException`, `InvalidStateTransitionException`, and a stub `TicketLifecycleService` (throwing `UnsupportedOperationException`).
   * Write `src/test/java/edu/university/helpdesk/domain/TicketLifecycleTest.java` testing:
     * Only `MANAGER` can assign `OPEN → ASSIGNED` (`SR-03`).
     * Valid transitions (`ASSIGNED → IN_PROGRESS`, `IN_PROGRESS → RESOLVED`, `RESOLVED → CLOSED`) and invalid jumps (`OPEN → CLOSED`, `OPEN → RESOLVED`) (`SR-04`).
     * Role & owner/assignee checks (`tech2` cannot start `tech1`'s ticket → unauthorized) (`SR-05`).
     * Mandatory resolution note (≥ 10 non-blank chars) on `IN_PROGRESS → RESOLVED` (`SR-06`).
   * Run `.\mvnw.cmd test -Dtest=TicketLifecycleTest` and **save the failure output**.
   * Commit:
     ```bash
     git add src/
     git commit -m "IT-13 [RED]: Add failing JUnit 5 tests for ticket state machine and role permissions (SR-03..SR-06)"
     ```
2. **GREEN Commit:**
   * Implement the state transition logic and role checks in `Ticket` and `TicketLifecycleService` until all tests pass.
   * Run `.\mvnw.cmd clean verify` (confirm all tests pass).
   * Commit:
     ```bash
     git add src/
     git commit -m "IT-13 [GREEN]: Implement ticket state machine, role permissions, and resolution note guard"
     ```
3. **REFACTOR Commit:**
   * Clean up transition table/maps or extract authorization helper methods without changing behavior.
   * Re-run `.\mvnw.cmd clean verify` and check JaCoCo report (`target/site/jacoco/index.html`).
   * Commit:
     ```bash
     git add src/
     git commit -m "IT-13 [REFACTOR]: Clean up transition guards and role validation helpers"
     ```
4. **Document TDD #2 Evidence:**
   * Create `docs/tdd/tdd-02-state-machine.md` (copy the format from `docs/tdd/tdd-01-ticket-validation.md`) with your exact Red/Green/Refactor commit hashes, failure output, pass output, and JaCoCo coverage.
   * Commit and push:
     ```bash
     git add docs/tdd/tdd-02-state-machine.md
     git commit -m "IT-13: Document TDD Cycle #2 Red-Green-Refactor evidence"
     git push -u origin feat/IT-13-state-machine
     ```

---

### Step 4 — Open PR & Hand Off to Buğra
1. Open a Pull Request from `feat/IT-13-state-machine` → `main` on GitHub.
2. Assign **Buğra** as reviewer and notify him that it is now his turn (`docs/guides/03-bugra-guide.md`).

---

## 2. Your Upcoming Tasks (Weeks 2–6)
- [ ] `IT-14` (Week 2): Create the **Core Domain Class Diagram** (`docs/uml/class-diagram.md`) and assemble **SRS v1** (`docs/srs.md`) using the Chapter 4 structure. Arrange 1 Independent Requirements Review (instructor or peer team) and log findings.
- [ ] **TDD #5** (Week 3): Priority-based assignment/resolution rules + **3 Integration Tests** (Controller + Service + Persistence) + update Traceability Matrix.
- [ ] **Fault Injection Experiment** (Week 4): Intentionally break 1 core rule in an isolated copy, show the JUnit test catches it, restore and show green pass (`docs/testing/fault-injection.md`). Verify core JaCoCo line coverage **≥ 80%**.
- [ ] **Independent Setup Trial** (Week 5): Follow Buğra's Setup Guide from scratch on a clean run, record timing (NFR-04: ≤ 15 min) and any guide improvements.
- [ ] **Process Improvement #2** (Week 5): Document second Kanban process improvement with before/after evidence.
- [ ] **Week 6:** Quick-Start user guide, unresolved limitations, AI usage log, and individual defense preparation.
