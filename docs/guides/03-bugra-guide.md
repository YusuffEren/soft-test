# Individual Task Guide — Buğra

**Role Focus:** CI/CD Pipeline, Persistence, Docker Packaging & Acceptance Testing  
**Current Turn Status:** ⏳ **Waiting for Alper to open PR (`feat/IT-13-state-machine`)**

---

## 1. What You Will Do Next (Right After Alper Opens His PR)

### Step 1 — Review & Merge Alper's Pull Request (`IT-13`)
1. Go to GitHub Pull Requests: https://github.com/YusuffEren/soft-test/pulls
2. Open Alper's PR: **`IT-13`** (`feat/IT-13-state-machine`).
3. Verify GitHub Actions CI is **GREEN** and check that Red/Green/Refactor commits + `docs/tdd/tdd-02-state-machine.md` are present.
4. Leave at least **1–2 substantive review comments** (check Decision Table rules `R1..R13` in `docs/04-specifications-and-decision-table.md`).
5. Approve and merge using **"Create a merge commit"** *(Do NOT squash!)*.

---

### Step 2 — Pull Latest `main` and Create Your Feature Branch
```bash
git clone https://github.com/YusuffEren/soft-test.git   # (if not cloned yet)
cd soft-test
git checkout main
git pull origin main
git checkout -b feat/IT-16-reopen-limit
```

---

### Step 3 — Execute TDD Cycle #3 (`IT-16`: Ticket Reopening Limit `reopenCount < 2`)
**Requirement to implement:** `SR-07` (see `docs/03-requirements-baseline.md` and `docs/05-scenarios-and-acceptance-criteria.md` AC-16.1 & AC-16.2).

Follow strict **Red → Green → Refactor** commits:
1. **RED Commit:**
   * Add `ReopenLimitExceededException`.
   * Write `src/test/java/edu/university/helpdesk/domain/TicketReopenLimitTest.java` testing:
     * Reopen #1 (`reopenCount: 0 → 1`, status `RESOLVED → REOPENED`) succeeds for ticket owner or `MANAGER`.
     * Reopen #2 (`reopenCount: 1 → 2`) succeeds.
     * Reopen #3 (`reopenCount == 2`) throws `ReopenLimitExceededException`, leaves status `RESOLVED`, and keeps `reopenCount == 2`.
     * Another requester (not owner) attempting reopen throws `UnauthorizedTransitionException`.
   * Run `.\mvnw.cmd test -Dtest=TicketReopenLimitTest` and **save the failure output**.
   * Commit:
     ```bash
     git add src/
     git commit -m "IT-16 [RED]: Add failing JUnit 5 tests for ticket reopening limit (SR-07)"
     ```
2. **GREEN Commit:**
   * Implement the `RESOLVED → REOPENED` rule and `reopenCount < 2` guard in `Ticket` / `TicketLifecycleService`.
   * Run `.\mvnw.cmd clean verify` (all tests green).
   * Commit:
     ```bash
     git add src/
     git commit -m "IT-16 [GREEN]: Enforce max 2 reopenings rule and increment reopenCount (SR-07)"
     ```
3. **REFACTOR Commit:**
   * Extract `MAX_REOPEN_COUNT = 2` constant and clean up transition handling if needed (or document why no structural refactor was needed).
   * Re-run `.\mvnw.cmd clean verify`.
   * Commit:
     ```bash
     git add src/
     git commit -m "IT-16 [REFACTOR]: Extract MAX_REOPEN_COUNT constant and clean up reopen guard"
     ```
4. **Document TDD #3 Evidence:**
   * Create `docs/tdd/tdd-03-reopen-limit.md` (same format as `docs/tdd/tdd-01-ticket-validation.md`) with commit hashes, failure/pass outputs, and JaCoCo coverage.
   * Commit and push:
     ```bash
     git add docs/tdd/tdd-03-reopen-limit.md
     git commit -m "IT-16: Document TDD Cycle #3 Red-Green-Refactor evidence"
     git push -u origin feat/IT-16-reopen-limit
     ```

---

### Step 4 — Open PR & Hand Off to Yusuf
1. Open a Pull Request from `feat/IT-16-reopen-limit` → `main` on GitHub.
2. Assign **Yusuf** as reviewer so the rotation (`Yusuf → Alper → Buğra → Yusuf`) completes its first full cycle.

---

## 2. Your Upcoming Tasks (Weeks 2–6)
- [ ] `IT-17` (Week 2): Create **2 UML Sequence Diagrams** (normal flow + failure/unauthorized path) in `docs/uml/` and expose initial REST endpoints (`POST /api/tickets`, `GET /api/tickets/{id}`, `PATCH /api/tickets/{id}/status`).
- [ ] `IT-09` (Week 2): Maintain `docs/risk-register.md` and feasibility notes.
- [ ] **TDD #6** (Week 3): Implement Service Dashboard summary & filtering (`SR-11`) with Red–Green–Refactor evidence (`docs/tdd/tdd-06-dashboard.md`).
- [ ] **CI Fail & Fix Evidence** (Week 3): Record 1 genuine (or explicitly labeled controlled) failed GitHub Actions CI run, root cause, and corrective fix in `docs/ci-evidence.md`.
- [ ] **Docker & Test Deployment** (Week 4): Add `Dockerfile`, `docker-compose.yml` (App + PostgreSQL + synthetic seed data), `docs/setup-guide.md`, and **3 Acceptance Tests**.
- [ ] **Rollback & Recovery Rehearsal** (Week 5): Demonstrate `v1.0.0` → faulty `v1.1.0` → rollback to `v1.0.0` with DB compatibility notes and `/api/health` smoke check.
- [ ] **Week 6:** Tag final release (`v1.0.0`), export evidence archive, verify instructor permissions, and prepare individual defense.
