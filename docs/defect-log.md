# Defect Log and Root-Cause Learning (`docs/defect-log.md`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Maintainer:** Yusuf (with Alper & Buğra)

This log records **four genuine defects** discovered during peer review, PostgreSQL integration testing, CI verification, and the `NFR-04` setup trial—not fabricated counts. Each defect is linked to its root cause, corrective commit, regression test, and process/pipeline lesson.

---

## Summary Table

| Defect ID | Category | Severity | Discovery Method | Affected Behavior / Req | Corrective Revision | Regression / Prevention |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **DEF-01** | Boundary / Persistence Integration | High | PR #10 Peer Review | Over-long notes (>1000) or user IDs (>255) returned HTTP `500` instead of `400` (`SR-02`, `SR-06`, `SR-12`) | `ee89cdd` (RED) → `250a5bc` (GREEN) in PR #11 | 5 domain tests (`InputLengthLimitTest`) + 2 API tests (`TicketApiTest`) + `CR-02` |
| **DEF-02** | Integration / Data Precision | Medium | PostgreSQL 16 Integration Test in `IT-22` *(risk anticipated in PR #10)* | `POST /api/tickets` timestamps (nanoseconds) did not equal `GET /api/tickets/{id}` timestamps (microseconds in PostgreSQL) (`SR-08`, `SR-10`) | `ab018ff` in PR #11 | `TicketPersistencePostgresTest` + Acceptance Scenarios 1–3 |
| **DEF-03** | CI Pipeline / Environment Config | High | Docker Engine 29 + CI Inspection (`IT-22`) | Testcontainers `1.20.6` failed with HTTP 400 and **silently skipped** all PostgreSQL & acceptance tests while CI stayed green (`R-15`) | `48b8fea`, `6ee10ee` in PR #11 | Pinned Testcontainers `1.21.4` + **new CI gate step** *"Verify Docker-backed tests ran"* |
| **DEF-04** | Build / Platform Portability | High | `NFR-04` Independent Setup Trial on Windows 11 (`IT-24`) | `docker compose up --build` failed on a default Windows clone: `./mvnw: not found` (exit 127), so the system could not be started (`NFR-04`) | `0a5dba9` in PR #13 | `.gitattributes` (`mvnw` / `*.sh` in LF) + `Dockerfile` strips CR + setup-guide §7 row; trial 2 passed in 73 s |

---

## Detailed Defect Analyses

### `DEF-01` — Unbounded Note & User ID Lengths Causing HTTP 500 at Database Commit
* **Symptom:** Submitting a resolution/transition note longer than 1,000 characters or a `requesterId`/`actorId`/`assigneeId` longer than 255 characters passed domain validation and threw a JPA `DataIntegrityViolationException` at transaction commit, returning HTTP `500 Internal Server Error`.
* **Discovery Method:** Code review on PR #10 (`IT-21` JPA persistence adapters) comparing domain validation rules against `@Column(length = ...)` definitions in `TicketEntity` and `AuditEntryEntity`.
* **Root Cause:** Domain validation (`SR-01`/`SR-02`/`SR-06` v1.0) only specified minimum note length (≥ 10) and non-blank user IDs, omitting upper bounds matching database column widths; `ApiExceptionHandler` had no safety-net handler for `DataIntegrityViolationException`.
* **Corrective Action:**
  1. Logged **`CR-02`** in `docs/change-log.md`.
  2. Followed TDD (`ee89cdd` RED: added 5 domain tests in `InputLengthLimitTest` + 2 API tests in `TicketApiTest`, with 6 failing in RED → `250a5bc` GREEN): added `InputLimits` (`MAX_NOTE_LENGTH = 1000`, `MAX_USER_ID_LENGTH = 255`) enforced in `TicketFactory` and `TicketLifecycleService`, plus a `DataIntegrityViolationException` → `400 VALIDATION_ERROR` mapper in `ApiExceptionHandler` that never exposes raw SQL details (`SR-12`).
* **Regression Evidence:** 5 domain tests in `InputLengthLimitTest` + 2 API tests in `TicketApiTest` + CI run `46925637345`.
* **Lesson & Change Produced:** **Requirement + Test change (`CR-02`)** — whenever a persisted string field is mapped, its maximum column length must be enforced in the domain layer and covered by boundary tests.

---

### `DEF-02` — Nanosecond vs. Microsecond Timestamp Mismatch on PostgreSQL
* **Symptom:** `createdAt` and `slaDeadline` returned immediately by `POST /api/tickets` carried full JVM `Clock.systemUTC()` nanosecond precision, whereas `GET /api/tickets/{id}` returned microsecond precision stored by PostgreSQL `timestamptz`, causing round-trip equality assertions to fail.
* **Discovery Method:** Anticipated as an open precision risk in PR #10's (`IT-21`) description and subsequently observed/reproduced when running `TicketPersistencePostgresTest` and HTTP acceptance tests against real PostgreSQL 16 via Testcontainers in `IT-22`.
* **Root Cause:** Production `DomainConfig` wired `Clock.systemUTC()` (nanosecond precision on modern JVMs), whereas PostgreSQL `timestamptz` stores microsecond precision.
* **Corrective Action:** Updated `DomainConfig` (`ab018ff`) to provide `Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000))` so application-generated timestamps match PostgreSQL storage precision deterministically before write.
* **Regression Evidence:** `TicketPersistencePostgresTest` and `Scenario1`–`Scenario3` acceptance tests verify exact `createdAt` and `slaDeadline` round-trip equality against PostgreSQL 16 (CI run `46925637345`).
* **Lesson & Change Produced:** **Test environment & clock policy** — H2 in-memory tests alone do not catch target-database timestamp precision semantics; align the injected `Clock` resolution with the target database and run integration/acceptance suites against PostgreSQL 16 in CI.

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
* **Lesson & Change Produced:** **CI Pipeline change** — never rely solely on exit code 0 when environment-dependent test suites exist; explicitly assert in CI that critical test classes ran with 0 skips.

---

### `DEF-04` — Docker Build Fails on a Default Windows Clone (CRLF `mvnw`)
* **Symptom:** On Windows 11, following `docs/setup-guide.md` §2–§3 on a fresh clone of `main` (`7209a89`), `docker compose up --build -d` stopped after 43 s with `/bin/sh: 1: ./mvnw: not found` and exit code 127. The app never started, so `NFR-04` failed.
* **Discovery Method:** `NFR-04` Independent Setup Trial on 2026-12-03 (`docs/setup-guide.md` §9, trial 1). The author's trial ran on macOS, where the problem cannot appear.
* **Root Cause:** Git for Windows installs with `core.autocrlf=true`, and the repository had no `.gitattributes`. `mvnw` was checked out with CRLF line endings, so its first line became `#!/bin/sh` followed by a carriage return, which the Linux shell in the `eclipse-temurin:21-jdk` build image cannot run. CI did not catch it because it checks out on Linux.
* **Corrective Action (`0a5dba9`):**
  1. Added `.gitattributes` so `mvnw` and `*.sh` always check out with LF (and `*.cmd` with CRLF).
  2. The `Dockerfile` strips carriage returns from `mvnw` before running it, so clones made before the fix also build.
  3. Added a troubleshooting row to `docs/setup-guide.md` §7.
* **Regression Evidence:** Trial 2 on the same machine and settings, from a fresh clone at `0a5dba9`: `git ls-files --eol mvnw` shows `w/lf`, the build succeeds, and the §4.7 PowerShell smoke test reaches `RESOLVED` 73 s after the clone started.
* **Lesson & Change Produced:** **Setup portability** — a setup guide is only verified on the platforms it was actually run on. Pin line endings for scripts that run inside Linux containers, and run the setup trial on a different OS from the author's.
