# Defect Log and Root-Cause Learning (`docs/defect-log.md`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Maintainer:** Yusuf (with Alper & Buğra)

This log records **three genuine defects** discovered during peer review, PostgreSQL integration testing, and CI verification—not fabricated counts. Each defect is linked to its root cause, corrective commit, regression test, and process/pipeline lesson.

---

## Summary Table

| Defect ID | Category | Severity | Discovery Method | Affected Behavior / Req | Corrective Revision | Regression / Prevention |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **DEF-01** | Boundary / Persistence Integration | High | PR #10 Peer Review | Over-long notes (>1000) or user IDs (>255) returned HTTP `500` instead of `400` (`SR-02`, `SR-06`, `SR-12`) | `ee89cdd` (RED) → `250a5bc` (GREEN) in PR #11 | `InputLengthLimitTest` (6 tests) + `CR-02` requirement update |
| **DEF-02** | Integration / Data Precision | Medium | PostgreSQL 16 Integration Test (`IT-22`) | `POST /api/tickets` timestamps (nanoseconds) did not equal `GET /api/tickets/{id}` timestamps (microseconds in PostgreSQL) (`SR-08`, `SR-10`) | `ab018ff` in PR #11 | `TicketPersistencePostgresTest` + Acceptance Scenarios 1–3 |
| **DEF-03** | CI Pipeline / Environment Config | High | Docker Engine 29 + CI Inspection (`IT-22`) | Testcontainers `1.20.6` failed with HTTP 400 and **silently skipped** all PostgreSQL & acceptance tests while CI stayed green (`R-15`) | `48b8fea`, `6ee10ee` in PR #11 | Pinned Testcontainers `1.21.4` + **new CI gate step** *"Verify Docker-backed tests ran"* |

---

## Detailed Defect Analyses

### `DEF-01` — Unbounded Note & User ID Lengths Causing HTTP 500 at Database Commit
* **Symptom:** Submitting a resolution/transition note longer than 1,000 characters or a `requesterId`/`actorId`/`assigneeId` longer than 255 characters passed domain validation and threw a JPA `DataIntegrityViolationException` at transaction commit, returning HTTP `500 Internal Server Error`.
* **Discovery Method:** Code review on PR #10 (`IT-21` JPA persistence adapters) comparing domain validation rules against `@Column(length = ...)` definitions in `TicketEntity` and `AuditEntryEntity`.
* **Root Cause:** Domain validation (`SR-01`/`SR-02`/`SR-06` v1.0) only specified minimum note length (≥ 10) and non-blank user IDs, omitting upper bounds matching database column widths; `ApiExceptionHandler` had no safety-net handler for `DataIntegrityViolationException`.
* **Corrective Action:**
  1. Logged **`CR-02`** in `docs/change-log.md`.
  2. Followed TDD (`ee89cdd` RED: 6 failing tests → `250a5bc` GREEN): added `InputLimits` (`MAX_NOTE_LENGTH = 1000`, `MAX_USER_ID_LENGTH = 255`) enforced in `TicketFactory` and `TicketLifecycleService`, plus a `DataIntegrityViolationException` → `400 VALIDATION_ERROR` mapper in `ApiExceptionHandler` that never exposes raw SQL details (`SR-12`).
* **Regression Evidence:** `InputLengthLimitTest` (6 tests) + `TicketApiTest` + CI run `46925637345` (89/89 passing).
* **Lesson & Change Produced:** **Requirement + Test change (`CR-02`)** — whenever a new persisted string field is added, its maximum length must be enforced in the domain layer and covered by a boundary test.

---

### `DEF-02` — Nanosecond vs. Microsecond Timestamp Mismatch on PostgreSQL
* **Symptom:** `createdAt` and `slaDeadline` returned immediately by `POST /api/tickets` differed by sub-microsecond nanoseconds from the values read back by `GET /api/tickets/{id}` when backed by PostgreSQL `timestamptz`.
* **Discovery Method:** Running `TicketPersistencePostgresTest` and HTTP acceptance tests against real PostgreSQL 16 via Testcontainers in `IT-22`.
* **Root Cause:** JVM `Clock.systemUTC()` on modern Linux/Windows emits nanosecond precision, whereas PostgreSQL `timestamptz` stores microsecond precision.
* **Corrective Action:** Updated `DomainConfig` (`ab018ff`) to provide `Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000))` so application-generated timestamps match PostgreSQL storage precision deterministically.
* **Regression Evidence:** `TicketPersistencePostgresTest` and `Scenario1`–`Scenario3` acceptance tests verify exact `createdAt` and `slaDeadline` round-trip equality against PostgreSQL 16 (CI run `46925637345`).
* **Lesson & Change Produced:** **Test environment policy** — H2 in-memory tests alone do not catch database-specific type/precision semantics; critical persistence and acceptance tests must run against the target PostgreSQL engine in CI.

---

### `DEF-03` — Silent Skipping of Docker-Backed Tests Under Docker Engine 29
* **Symptom:** With Spring Boot 3.4.5's default Testcontainers `1.20.6`, Docker Engine 29 rejected the older Docker API request with HTTP 400, causing JUnit's `@Testcontainers(disabledWithoutDocker = true)` behavior to **silently skip** all PostgreSQL integration and acceptance tests while reporting `BUILD SUCCESS`.
* **Discovery Method:** Local verification of `IT-22` on Docker 29 inspecting Surefire test counts (noticing skipped Docker-backed classes).
* **Root Cause:** Incompatible Testcontainers version (`1.20.6`) combined with no CI assertion checking that Docker-backed test suites actually executed rather than being skipped.
* **Corrective Action:**
  1. Pinned `testcontainers.version` to `1.21.4` in `pom.xml` (`48b8fea`).
  2. Added a mandatory CI verification step **`"Verify Docker-backed tests ran"`** in `.github/workflows/ci.yml` (`6ee10ee`) that checks Surefire XML reports and fails the pipeline if PostgreSQL or acceptance tests were skipped or had zero executions.
  3. Recorded risk `R-15` in `docs/risk-register.md`.
* **Regression Evidence:** GitHub Actions CI run `46925637345` executed all **89/89 tests with 0 skipped**, passing the new Docker-test verification step.
* **Lesson & Change Produced:** **CI Pipeline change** — never rely solely on exit code 0 when optional/environment-dependent test suites exist; explicitly assert in CI that critical test classes ran with 0 skips.
