# Individual Task Guide — Yusuf

**Role Focus:** Kanban Flow Coordinator, Domain Core, Change & Defect Tracking  
**Current Turn Status:** ✅ **Final Review & `IT-26` Completed — Ready for Alper/Buğra to merge PR #15 & tag `v1.0.0`**

---

## 0. Final Review & `IT-26` — Completed
- [x] **Step 1 — Reviewed & merged Buğra's `IT-25` PR #14 (`feat/IT-25-benchmark-rollback-release`)** with a merge commit (`1ca8a05`).
- [x] **Step 2 — Pre-Release Completion (`feat/IT-26-yusuf-ai-log-and-nfr02`, PR #15):**
  * Filled in Yusuf's AI usage row in `docs/ai-and-dependencies-log.md` §1.2 and updated §1.3 commit counts (`R-14` mitigated).
  * Enabled `main` branch protection on GitHub requiring 1 PR approval + `build-and-test` status check (`R-13` closed).
  * Executed 10 consecutive domain JUnit runs (590 executions, 0 failures) on `UTC+03:00` Windows 11 host (`docs/testing/nfr-02-determinism.md`, `NFR-02` verified, `R-01` closed).
  * Handed off PR #15 for final merge + `v1.0.0` release tag by **Buğra** (and Independent Review `R-10` by **Alper** when conducted).

---

## 0a. Rotation 4 — Completed
- [x] **Step 1 — Reviewed & merged Buğra's PR #11 (`IT-22`)** with a merge commit after verifying CI run `46925637345` (89/89 passing, 0 skipped, Docker-backed tests verified).
- [x] **Step 2 — Week 5–6 Deliverables (`feat/IT-23-cr02-defects-and-evidence`, PR #12):**
  * Added **`CR-02`** (Domain Input Length Bounds & Safe Persistence Error Mapping) to `docs/change-log.md`.
  * Wrote `docs/defect-log.md` analyzing **3 genuine defects** (`DEF-01`, `DEF-02`, `DEF-03`) with root causes, corrective commits, regression tests, and pipeline/requirement lessons.
  * Wrote `docs/client-acceptance.md` (Simulated Client acceptance & honest unresolved limitations).
  * Created Master Evidence Index (`docs/evidence-index.md`) and Final Project Report draft (`docs/07-final-report.md`).
  * Handed off Rotation 4 to **Alper** via PR #12.

---

## 0b. Rotation 3 — Completed (After PR #6)
- [ ] **Step 1 — Review & Merge Buğra's PR #6 (`feat/IT-17-rest-and-sequence`):**
  1. Verify CI is **GREEN** (61/61 tests). Check the TDD #6 commits: RED (`e774835`), GREEN (`aee24a8`), REFACTOR (`fa58cc8`), and `docs/tdd/tdd-06-dashboard.md`.
  2. Suggested review focus:
     * the error codes in `ApiExceptionHandler` against Form-Based Spec #1 (including `REOPEN_LIMIT_EXCEEDED` kept distinct, per your PR #3 note);
     * the `OI-01` / `OI-03` decisions in `docs/srs.md` §9.2 (the `OI-01` minutes rule is still yours for the ticket detail view);
     * whether the sequence diagrams (`docs/uml/sequence-diagrams.md`) match the State Diagram from `IT-11`.
  3. Approve and merge using **"Create a merge commit"** *(Do NOT squash!)*.
- [ ] **Step 2 — Your next work item** per the Kanban board (Week 3), then open the next PR and request **Alper** as reviewer.

---

## 1. Completed So Far
- [x] `IT-01`: Project Proposal (`docs/01-proposal.md`)
- [x] `IT-02`: Kanban Board Policies & Week 1–2 Task Plan (`docs/02-kanban-board-and-week1-tasks.md`)
- [x] `IT-04` / `IT-07`: Java 21 + Spring Boot + Maven Wrapper + JUnit 5 + JaCoCo + GitHub Actions CI setup
- [x] `IT-05` / `IT-06` / `IT-08`: Requirements Baseline v1.0, Form-Based Specs, Decision Table, Scenarios & Acceptance Criteria
- [x] `IT-10` (**TDD #1**): Ticket Creation & Validation (`SR-01`, `SR-02`, `SR-08`) completed on branch `feat/IT-10-ticket-validation` with Red (`6fec117`) → Green (`ece9695`) → Refactor (`2b961dc`) commits and `docs/tdd/tdd-01-ticket-validation.md`.

---

## 2. Immediate Handoff Action (Before Passing to Alper)
1. Open the Pull Request on GitHub:  
   https://github.com/YusuffEren/soft-test/pull/new/feat/IT-10-ticket-validation
2. Set PR Title: `IT-10: Ticket creation & validation rules (SR-01, SR-02, SR-08)`
3. Request **Alper** as reviewer and notify him that it is now his turn (`docs/guides/02-alper-guide.md`).
4. **Pause here** — wait for Alper and Buğra to complete their turns before starting your next coding branch.

---

## 3. Upcoming Tasks (After Buğra's Turn)

### Week 2 (Remaining)
- [ ] `IT-11`: Create **UML Use Case Diagram** and **UML State Diagram** (`OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED/REOPENED`) in `docs/uml/`.
- [ ] `IT-12`: Review **Alper's** PRs (`IT-13`, `IT-14`) or **Buğra's** PR (`IT-16`, `IT-17`) per rotation, and record Week 2 Kanban Flow Metrics (Throughput, Cycle Time, WIP breaches).
- [ ] `IT-03`: Record Simulated Client Interview #1 notes in `docs/elicitation-notes.md`.

### Weeks 3–4 (Progress Review & Change Challenge)
- [ ] Compile **Week 3 Integrated Progress Report**.
- [ ] Log **Change Challenge #1** (`Priority-Based Escalation Policy`) in `docs/change-log.md`.
- [ ] **TDD #4 (`IT-19`):** Implement SLA deadline evaluation (`SR-08`, `SR-09`) with injected UTC `Clock` (Red → Green → Refactor + `docs/tdd/tdd-04-sla-deadline.md`).
- [ ] Implement the Escalation Policy change and document revised tests + regression results.
- [ ] Analyze 1 Kanban bottleneck and document **Process Improvement #1** (before/after metrics).

### Weeks 5–6 (Final Delivery & Defense)
- [ ] Log **Change #2** in `docs/change-log.md`.
- [ ] Maintain `docs/defect-log.md` and analyze **3 significant defects** with root causes and prevention actions.
- [ ] Record client/role-player usability & acceptance feedback.
- [ ] Assemble `docs/evidence-index.md` and **Final Report**; coordinate 15-minute team demo.
