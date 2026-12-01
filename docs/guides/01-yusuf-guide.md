# Individual Task Guide — Yusuf

**Role Focus:** Kanban Flow Coordinator, Domain Core, Change & Defect Tracking  
**Current Turn Status:** ✅ **Initial Turn Completed — Handing off to Alper**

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
