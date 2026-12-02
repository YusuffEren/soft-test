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
