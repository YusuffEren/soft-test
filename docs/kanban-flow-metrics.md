# Kanban Flow Metrics & Process Observations (`IT-12`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow  
**Coordinator:** Yusuf (with Alper & Buğra)  
**Workflow Columns & WIP Limits:** `Backlog` → `Ready (WIP: 4)` → `In Progress (WIP: 3)` → `In Review (WIP: 2)` → `Done`  
**Cycle Time Definition:** Elapsed time from when a work item enters `In Progress` (feature branch created / work started) until it is merged to `main` and meets the Definition of Done (`Done`).

---

## 1. Completed Work Items Log (Weeks 1–2 Baseline)

| Item ID | Title | Owner | Reviewer | Started (`In Progress`) | Merged (`Done`) | Cycle Time (approx.) | TDD / CI Evidence |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `IT-01` | Proposal & initial docs | Yusuf | Team | 2026-11-30 10:25 | 2026-11-30 10:32 | ~0.1 h | `933382d` |
| `IT-04/07` | Java 21 Spring Boot skeleton & GitHub Actions CI | Yusuf / Alper / Buğra | Team | 2026-11-30 10:32 | 2026-11-30 10:36 | ~0.1 h | `b63bd33` (CI green) |
| `IT-05/06/08` | Requirements baseline, Form Specs, Decision Table, Scenarios | Yusuf / Alper / Buğra | Team | 2026-11-30 10:39 | 2026-11-30 10:41 | ~0.1 h | `25d3fcf` |
| `IT-10` | TDD #1: Ticket creation & validation (`SR-01..02`) | Yusuf | Alper (post-merge) | 2026-11-30 07:41 UTC | 2026-11-30 07:47 UTC | ~0.1 h | PR #1 (`9f63668`), 7/7 tests, 98.6% cov |
| `IT-13` | TDD #2: State machine & role permissions (`SR-03..06`) | Alper | Buğra | 2026-11-30 21:23 UTC (PR opened) | 2026-12-01 15:12 UTC | ~17.8 h (`In Review` wait) | PR #2 (`6799594`), 18/18 tests |
| `IT-16` | TDD #3: Reopening limit (`SR-07`) | Buğra | Yusuf | 2026-12-01 15:13 UTC (PR opened) | 2026-12-01 15:27 UTC | ~0.2 h | PR #3 (`74a53cb`), 25/25 tests, 96.8% cov |

---

## 2. Flow Summary (Checkpoint 1 — First Rotation Complete)
* **Throughput (Rotation 1):** 6 tracked work items completed (including **3 full Red–Green–Refactor TDD cycles**, 1 per team member).
* **WIP Limit Compliance:** `In Progress` never exceeded 3 (stayed at 1–2); `In Review` never exceeded 2 (0 WIP breaches).
* **Current Work Item Age:** All started Week 1–2 core domain items (`IT-10`, `IT-13`, `IT-16`) are now `Done`.

---

## 3. Observed Bottleneck #1 & Planned Action (For Process Improvement #1)
* **Observation:**
  1. On **PR #1 (`IT-10`)**, the PR was merged before Alper completed his peer review, requiring a post-merge review comment (`2026-11-30 21:03Z`) with two uncovered boundary cases (`description > 1000`, `null` fields, whitespace trim `"  ab  "`).
  2. On **PR #2 (`IT-13`)** and **PR #3 (`IT-16`)**, wait time in `In Review` accounted for the majority of Cycle Time (~3 hours) while the next member waited for the handoff.
* **Action Taken (Effective Immediately in Rotation 2):**
  1. **Strict Pre-Merge Review Gate:** Never merge a PR before the assigned peer leaves a substantive review and approves (already applied successfully on PR #2 and PR #3).
  2. **Follow-Up Hardening:** Address Alper's PR #1 review suggestions in `TicketCreationTest` during `IT-19` so review feedback visibly translates into code/test improvements.
  3. **Track Before/After Metrics:** Compare Rotation 2 (`IT-19`, `IT-14`, `IT-17`) review wait time and pre-merge review compliance as **Process Improvement #1** in Week 4.

---

## 4. Process Improvement #1 — Before-and-After Evidence (Rotation 1 vs. Rotation 2)

| Metric | Before (Rotation 1: PR #1–#3) | After (Rotation 2+: PR #4–#11) | Evidence / Notes |
| :--- | :--- | :--- | :--- |
| **Pre-Merge Peer Review Compliance** | **66.7%** (2 of 3 PRs reviewed pre-merge; PR #1 merged before review and reviewed post-merge) | **100%** (all PRs #4–#11 reviewed & approved before merge) | GitHub PR #1–#11 review trails |
| **Max `In Review` Wait Time** | **~17.8 hours** (PR #2 opened 2026-11-30 21:23 UTC, merged 2026-12-01 15:12 UTC) | **< 30 minutes** on PRs #3–#5; all subsequent PRs reviewed well within 24 h | GitHub PR timestamps & `docs/risk-register.md` (`R-04`) |
| **Automated Coverage Enforcement** | Manual JaCoCo inspection only (CI could pass at 0% coverage) | **Automated `OR-02` ≥ 80% CI Gate** (`jacoco:check`) | PR #8 (`16d11f6`, `docs/ci-evidence.md`) |
| **WIP Limit Breaches** | 0 | 0 | `In Progress` ≤ 3, `In Review` ≤ 2 maintained |

* **Conclusion:** Introducing explicit turn-by-turn handoff guides (`docs/guides/`) and enforcing pre-merge review + automated CI coverage gating eliminated premature merges and cut review wait times significantly.

---

## 5. Process Improvement #2 — Fail the Build When Docker-Backed Tests Are Skipped (`DEF-03`, `R-15`)

* **Author:** Alper (Rotation 4, `IT-24`) · **Measured on:** 2026-12-02
* **Change introduced by:** Buğra in PR #11 (`6ee10ee`), CI step *"Verify Docker-backed tests ran (no silent skips)"* in `.github/workflows/ci.yml`.

### 5.1 Problem Observed
From `IT-22` on, 4 test classes (7 tests) need Docker: `TicketPersistencePostgresTest` (3), `Scenario1NormalLifecycleAcceptanceTest` (1), `Scenario2UnauthorizedAndInvalidTransitionAcceptanceTest` (1) and `Scenario3BoundariesAndConcurrencyAcceptanceTest` (2). They use `@Testcontainers(disabledWithoutDocker = true)`, so when Docker is unreachable JUnit marks them **skipped**, and Maven still reports `BUILD SUCCESS`. Item 4 of the Definition of Done (`docs/02-kanban-board-and-week1-tasks.md`) only required the CI pipeline to pass, so a green build could contain **zero** PostgreSQL or acceptance test executions. This happened for real with Testcontainers `1.20.6` against Docker Engine 29 (`DEF-03`).

### 5.2 Process Change
CI now treats "skipped" as "failed" for these suites: after `mvnw verify`, the job fails if any Docker-backed Surefire report has `skipped > 0`, or if the reports are missing. **Proposed in this PR (for team agreement in the review):** DoD item 4 becomes v1.1: **"CI green *and* the Docker-backed suites executed with 0 skips"**, checked by the pipeline instead of by a reviewer reading test counts.

### 5.3 Before-and-After Evidence

| Metric | Before (no guard) | After (guard in CI) | Evidence |
| :--- | :--- | :--- | :--- |
| Outcome when Docker is unreachable | `BUILD SUCCESS`; `Tests run: 89, Failures: 0, Errors: 0, Skipped: 7` | Pipeline **fails** (exit code 1) and lists the 4 skipped classes | Local run on `feat/IT-24-setup-trial-and-pi2` (`4fc9108`), Docker daemon stopped, then the guard script from `ci.yml` run on the same reports |
| Docker-backed tests executed in a green CI run | Not checked (0–7 possible) | **7/7 executed, 0 skipped** | CI run `46925637345` (PR #11): 89/89 tests, guard step passed |
| Who detects a silent skip | A person who happens to read Surefire counts (how `DEF-03` was found) | The pipeline, on every push and PR | `.github/workflows/ci.yml` |

Local "before" output (guard step applied to the reports of a build that had just printed `BUILD SUCCESS`):
```text
Tests run: 89, Failures: 0, Errors: 0, Skipped: 7
BUILD SUCCESS
Docker-backed tests were skipped:
target/surefire-reports/TEST-edu.university.helpdesk.persistence.TicketPersistencePostgresTest.xml
target/surefire-reports/TEST-edu.university.helpdesk.acceptance.Scenario1NormalLifecycleAcceptanceTest.xml
target/surefire-reports/TEST-edu.university.helpdesk.acceptance.Scenario2UnauthorizedAndInvalidTransitionAcceptanceTest.xml
target/surefire-reports/TEST-edu.university.helpdesk.acceptance.Scenario3BoundariesAndConcurrencyAcceptanceTest.xml
(guard exit code 1)
```

### 5.4 Limits
* The guard runs only in CI. A developer without Docker still gets `BUILD SUCCESS` locally with 7 skipped tests; `docs/setup-guide.md` §6 already warns about this.
* It matches report files by name (`*Postgres*`, `*AcceptanceTest`). A new Docker-backed class with a different name would not be covered. Proposed convention (needs team agreement): name new Docker-backed test classes so that they match.

### 5.5 Flow Data for Rotations 2–4 (context, from GitHub timestamps)

| PR | Lines changed | Files | Opened → first review | Review result |
| :--- | ---: | ---: | :--- | :--- |
| #4 (`IT-19`) | 465 | 11 | 23 min | Approved |
| #5 (`IT-14`) | 843 | 11 | 7 min | Approved |
| #6 (`IT-17`) | 1,088 | 24 | 19 h 32 min | Approved |
| #7 (`IT-09`) | 77 | 4 | 20 h 25 min | Approved |
| #8 (CI gate) | 127 | 4 | 19 h 06 min | Approved |
| #9 (`CR-01`) | 287 | 14 | 1 h 13 min | Approved |
| #10 (`IT-21`) | 1,123 | 26 | 3 h 09 min | Approved, with 1 defect found (`DEF-01`) |
| #11 (`IT-22`) | 1,094 | 27 | 6 min | Approved |
| #12 (`IT-23`) | 274 | 8 | 25 min | Changes requested (4 factual fixes) |

* **Observation:** the three overnight waits (#6–#8) were PRs opened in the evening and picked up the next morning; since Rotation 3 every first review came within about 3 hours. Review time does not grow with PR size: #11 (1,094 lines) was approved in 6 minutes, while the review of #10 (1,123 lines) took 3 hours and found `DEF-01`.
* **Suggested next step (not yet adopted):** keep feature PRs under about 500 changed lines where possible, and for large PRs have the reviewer list what they checked, so a fast approval is visibly a full review.
