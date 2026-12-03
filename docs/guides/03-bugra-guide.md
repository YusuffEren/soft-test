# Individual Task Guide — Buğra

**Role Focus:** CI/CD Pipeline, Persistence, Docker Packaging & Acceptance Testing  
**Current Turn Status:** ✅ **Rotation 4 done (PR #13 merged, `IT-25` PR open for Yusuf). Left: tag `v1.0.0` after the merge**

---

## 0. Rotation 4 — Final Turn (Week 5–6)
- [x] **Step 1 — Review & Merge Alper's `IT-24` PR (`feat/IT-24-setup-trial-and-pi2`):**
  1. Verify CI is **GREEN** (89 tests, the Docker-test guard passes).
  2. Review:
     * `docs/kanban-flow-metrics.md` §5: Process Improvement #2 is built on your CI guard from PR #11. Check that the before/after evidence matches your fix, and that the DoD v1.1 wording in `docs/02-kanban-board-and-week1-tasks.md` is right.
     * `docs/srs.md` v1.2: the `CR-02` changes and the new traceability rows for PostgreSQL and the acceptance tests.
     * `docs/ai-and-dependencies-log.md`: fill in **your own row** in §1.2 (how you used AI tools and how you checked the output), and check the dependency table against `pom.xml`, the `Dockerfile` and `docker-compose.yml`.
  3. Approve and merge using **"Create a merge commit"** *(Do NOT squash!)*.
- [x] **Step 2 — `NFR-01` Benchmark** *(`IT-25`: p95 7.6–9.0 ms, `docs/testing/nfr-01-benchmark.md`)*: `GET /api/dashboard` p95 ≤ 200 ms with 10 concurrent requests on 1,000 synthetic tickets (`SEED_TICKET_COUNT=1000`). Record the script, the environment and the real numbers.
- [x] **Step 3 — Rollback & Recovery Rehearsal** *(`IT-25`: `docs/release/rollback-rehearsal.md`, `scripts/smoke-check.sh`)*: `v1.0.0` → faulty `v1.1.0` → rollback to `v1.0.0`, with DB compatibility notes and a `/api/health` smoke check.
- [ ] **Step 4 — Tag `v1.0.0`** once PR #12, the `IT-24` PR and your benchmark/rollback work are merged and CI on `main` is green. *(PR #12 and #13 merged; waiting for Yusuf to merge the `IT-25` PR.)*
  ```bash
  git checkout main && git pull
  git tag -a v1.0.0 -m "soft-test v1.0.0: final assessment release" && git push origin v1.0.0
  ```
- **Still open elsewhere (not your task):** `NFR-04` Independent Setup Trial (Alper), Independent Requirements Review and `CONF-03` (Alper, `R-10`).

---

## 0a. Rotation 3 — Completed (PR #10 merged, PR #11 delivered)
- [x] **Step 1 — Review & Merge Alper's PR #10 (`feat/IT-21-integration-and-fault-injection`):**
  1. Verify CI is **GREEN** (72 tests).
  2. Review the JPA adapters in `edu.university.helpdesk.persistence`. Suggested focus:
     * entity mapping and column sizes;
     * the transaction boundary on `PATCH /status`;
     * `@Version` with the `409 CONCURRENT_UPDATE` mapping.
  3. Check that the 4 integration tests and `docs/testing/fault-injection.md` are convincing evidence.
  4. Approve and merge using **"Create a merge commit"** *(Do NOT squash!)*.
- [x] **Step 2 — Docker & Test Deployment (Week 4)** *(`IT-22`, branch `feat/IT-22-docker-test-deployment`; NFR-01 benchmark and rollback rehearsal are still open)*:
  1. Add a `Dockerfile` and a `docker-compose.yml` (App + PostgreSQL + synthetic seed data). Add the `org.postgresql:postgresql` runtime dependency and set `spring.datasource.url` / username / password through environment variables. The JPA adapters work unchanged; `spring.jpa.hibernate.ddl-auto=update` creates the tables.
  2. Re-run `TicketPersistenceIntegrationTest` against PostgreSQL (e.g. a Testcontainers or Compose profile) to close `R-06`, and confirm the `@Version` conflict test there (`R-07`).
  3. Write `docs/setup-guide.md` and **3 Acceptance Tests** (Scenarios 1–3).
  4. Push, open a PR, and request **Yusuf** as reviewer.

---

## 0b. Rotation 2 — Completed
- [x] Rotation 1 Complete: Reviewed & merged PR #2 (`IT-13`), delivered PR #3 (`IT-16` TDD #3).
- [x] **Step 1 — Review & Merge Alper's PR #5 (`feat/IT-14-srs-and-integration`):**
  1. Open PR #5 on https://github.com/YusuffEren/soft-test/pulls (`IT-14` Class Diagram + SRS v1 + TDD #5 Audit Trail).
  2. Verify CI is **GREEN** (41/41 tests). Check that the RED (`acd749f`), GREEN (`5496e4d`) and REFACTOR (`26662de`) commits and `docs/tdd/tdd-05-audit-trail.md` are present.
  3. Leave substantive review comments. Suggested focus:
     * whether the audit-entry fields match Form-Based Spec #1;
     * `CONF-03` (should rejected attempts be audited?);
     * the `AuditTrail` port design for your upcoming JPA persistence adapter.
  4. Approve and merge using **"Create a merge commit"** *(Do NOT squash!)*.
- [x] **Step 2 — Start `IT-17` on a new branch (`feat/IT-17-rest-and-sequence`):**
  1. Create 2 UML Sequence Diagrams (normal flow + unauthorized/reopen-limit failure path) in `docs/uml/` and link them from `docs/srs.md` §7.
  2. Expose `POST /api/tickets`, `GET /api/tickets/{id}`, `PATCH /api/tickets/{id}/status`, mapping the domain exceptions to `400`/`403`/`409`/`404` (closes `OI-04` in `docs/srs.md`).
  3. **TDD #6:** Service Dashboard (`SR-11`) with Red → Green → Refactor + `docs/tdd/tdd-06-dashboard.md`. Decide `OI-01`/`OI-03` (SLA minutes rounding, late-resolved breach count) first.
  4. Push the branch, open PR #6, and request **Yusuf** as reviewer.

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
- [x] `IT-09` (Week 2): Maintain `docs/risk-register.md` and feasibility notes. *(v1.0 done; review it at each checkpoint)*
- [ ] **TDD #6** (Week 3): Implement Service Dashboard summary & filtering (`SR-11`) with Red–Green–Refactor evidence (`docs/tdd/tdd-06-dashboard.md`).
- [x] **CI Fail & Fix Evidence** (Week 3, done early in PR #8, controlled failure + OR-02 coverage gate): Record 1 genuine (or explicitly labeled controlled) failed GitHub Actions CI run, root cause, and corrective fix in `docs/ci-evidence.md`.
- [x] **Docker & Test Deployment** (Week 4, `IT-22`): Add `Dockerfile`, `docker-compose.yml` (App + PostgreSQL + synthetic seed data), `docs/setup-guide.md`, and **3 Acceptance Tests**.
- [x] **Rollback & Recovery Rehearsal** (Week 5, `IT-25`): Demonstrate `v1.0.0` → faulty `v1.1.0` → rollback to `v1.0.0` with DB compatibility notes and `/api/health` smoke check.
- [ ] **Week 6:** Tag final release (`v1.0.0`), export evidence archive, verify instructor permissions, and prepare individual defense.
