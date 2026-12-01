# Requirements Elicitation Notes (`IT-03`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Lead:** Yusuf (with Alper & Buğra)  
**Client Mode:** **Simulated Client** (University IT Support Unit Manager — explicitly simulated per Section 2 of the project guide; no real organizational interviews are fabricated).

---

## 1. Elicitation Technique #1 — Structured Simulated Client Interview
* **Session Date:** 2026-11-30 (Week 1)
* **Participants:** Yusuf (Interviewer), Alper (Note-taker / Requirements Analyst), Simulated Client Role (University IT Support Unit Manager)
* **Objective:** Identify pain points in campus IT request handling, clarify role boundaries, and establish MVP workflow rules.

### Key Questions, Findings, Assumptions & Requirement Candidates

| # | Interview Question | Observed / Simulated Finding | Assumptions / Open Questions | Derived Requirement Candidates |
| :---: | :--- | :--- | :--- | :--- |
| **Q1** | How do students and staff currently report IT issues, and what fails most often? | Requests arrive via ad-hoc emails and hallway conversations. Tickets lack consistent category/priority and frequently get lost. | Synthetic user accounts (`student1`, `tech1`, `mgr1`) will be used in MVP instead of campus SSO/LDAP. | `UR-01`, `SR-01`, `SR-02` |
| **Q2** | Who is allowed to assign tickets and change ticket statuses? | Only the IT Manager should assign incoming `OPEN` tickets to technicians. Technicians should only update tickets assigned to them, not other technicians' tickets. | Managers may perform supervisory overrides when a technician is unavailable, while still respecting note/reopen guards. | `UR-02`, `UR-03`, `SR-03`, `SR-04`, `SR-05` |
| **Q3** | What prevents tickets from being closed prematurely without a real fix? | Technicians sometimes close tickets without explaining what was done, causing students to complain again. | Minimum 10 non-blank characters is sufficient as a resolution note check for MVP. | `SR-06` |
| **Q4** | Should requesters be able to reopen resolved tickets? | Requesters want unlimited reopenings, whereas the IT Manager wants strict closure discipline so SLA metrics are not distorted. | **Conflict (`CONF-01`) resolved:** Allow up to 2 reopenings (`reopenCount < 2`); a 3rd attempt returns `REOPEN_LIMIT_EXCEEDED` and requires manager escalation. | `UR-04`, `SR-07` |
| **Q5** | How should urgency and response deadlines be tracked for classroom/lab outages? | Course instructors are impacted when classroom projectors/PCs stay broken. The manager wants clear response deadlines by priority and a quick summary view. | **Ambiguity (`CONF-02`) resolved:** Fixed UTC SLA windows (`CRITICAL` 2h, `HIGH` 8h, `MEDIUM` 24h, `LOW` 72h); strictly overdue when `now > slaDeadline`. | `UR-05`, `UR-06`, `SR-08`, `SR-09`, `SR-11`, `NFR-01`, `NFR-02` |

---

## 2. Elicitation Technique #2 — Synthetic Process & Document Analysis
* **Session Date:** 2026-11-30 (Week 1)
* **Artifact Analyzed:** Representative synthetic campus IT email/spreadsheet request log (15 sample entries modeled on typical university lab/classroom tickets).
* **Focus:** Identify recurring data quality issues, lifecycle gaps, and boundary conditions not immediately voiced in the interview.

### Findings & Derived Requirements
1. **Missing or Unclear Fields:** 4 of 15 sample entries had vague 1–2 word subjects (`"PC"`, `"help"`) or no description. → Led to explicit boundary rules in `SR-01` and `SR-02` (`title` 3–120 chars, `description` 10–1000 chars, trimmed).
2. **State-Jump Anomalies:** Sample log showed tickets jumping directly from `OPEN` to `CLOSED` with no assignee or resolution record. → Led to strict state-machine validation (`SR-04`) and audit trail persistence (`SR-10`).
3. **Timezone / Boundary Confusion:** Entries near deadline boundaries caused disputes over whether a ticket was overdue. → Led to UTC standardization via injected `java.time.Clock` (`SR-08`, `SR-09`, `NFR-02`) and explicit boundary rule (`now == slaDeadline` is on time; `now > slaDeadline` is overdue).
4. **Deferred Scope Confirmation:** External email notifications, AI auto-diagnosis, and SSO/LDAP appeared as nice-to-have wishes, not core MVP blockers; explicitly moved to Deferred Features in `docs/01-proposal.md`.

---

## 3. Planned Independent Requirements Review (Week 2)
* **Next Action:** Alper (`IT-14`) will assemble `docs/srs.md` and conduct an independent requirements review with the course instructor or a peer team, logging all findings and revisions in the SRS change history.
