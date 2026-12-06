# Simulated Client Acceptance & Usability Review (`docs/client-acceptance.md`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Client Mode:** **Simulated Client** — University IT Support Unit Manager *(explicitly labeled as simulated per Section 2; no real organizational sign-off is fabricated)*  
**Review Date:** 2026-12-02 (Week 5 Checkpoint)  
**Participants:** Yusuf (Coordinator), Alper, Buğra, Simulated Client Role

---

## 1. Acceptance Checklist Against Core User Requirements

| Req ID | Capability | Automated Verification Evidence | Simulated Client Verdict |
| :--- | :--- | :--- | :--- |
| **UR-01** | Submit & classify IT tickets (`SR-01`, `SR-02` v1.1) | `TicketCreationTest` (9), `InputLengthLimitTest` (5 domain) + 2 API boundary tests in `TicketApiTest`, `Scenario1NormalLifecycleAcceptanceTest` | ✅ **Accepted** |
| **UR-02** | Manager-only assignment to technicians (`SR-03`) | `TicketLifecycleTest` (11), `Scenario1` & `Scenario2` Acceptance Tests | ✅ **Accepted** |
| **UR-03** | Controlled lifecycle, role checks, mandatory resolution notes & audit trail (`SR-04..06`, `SR-10`) | `TicketLifecycleTest`, `TicketAuditTrailTest` (7), `TicketPersistenceIntegrationTest` & `TicketPersistencePostgresTest` | ✅ **Accepted** |
| **UR-04** | Fair reopening limit (`reopenCount < 2`, `SR-07`) | `TicketReopenLimitTest` (7), `Scenario3BoundariesAndConcurrencyAcceptanceTest` | ✅ **Accepted** |
| **UR-05** | Deterministic UTC SLA deadlines & CR-01 Priority Escalation (`SR-08`, `SR-09` v1.1) | `SlaEvaluationTest` (11), `Scenario3BoundariesAndConcurrencyAcceptanceTest` | ✅ **Accepted** |
| **UR-06** | Service dashboard summary & filters including escalated count (`SR-11` v1.1) | `ServiceDashboardTest` (7), `DashboardApiTest` (3), Docker smoke test (30 seeded tickets) | ✅ **Accepted** |

---

## 2. Non-Functional Requirements (NFR) Verification Status

| NFR ID | Target | Current Status | Evidence / Remaining Action |
| :--- | :--- | :--- | :--- |
| **NFR-01** | `GET /api/dashboard` p95 ≤ 200 ms (10 concurrent requests, 1,000 synthetic tickets in Docker) | ✅ **Verified** | `docs/testing/nfr-01-benchmark.md` (2026-12-04, `scripts/benchmark-dashboard.py`): p95 **7.6–9.0 ms** in 3 warm runs and 11.0 ms on a cold start, 0 errors in 1,000 requests each. Headroom: 32.9 ms at 10,000 tickets. Measured on one laptop with the load generator on the same host. |
| **NFR-02** | 0% flakiness across 10 consecutive runs via injected UTC `Clock` | ✅ **Verified** | `docs/testing/nfr-02-determinism.md` (2026-12-06): **10/10 consecutive runs** of all 59 domain unit tests (`590` executions, `0` failures, `0` skips) passed on a `UTC+03:00` (`Turkey Standard Time`) Windows 11 host. Across CI history, no test ever failed intermittently (the only failed CI runs were the controlled `OR-02` failure and one transient Maven Central download error). |
| **NFR-03** | 100% unauthorized transitions (across 3 roles × 6 states) return `403 Forbidden` with 0 state mutations | 🟡 **Partially Verified** | Core role/ownership paths verified across `TicketLifecycleTest`, `TicketApiTest`, `TicketPersistenceIntegrationTest`, and `Scenario2` Acceptance Test; exhaustive 3 × 6 role/state matrix test pending (`docs/srs.md` §6.3). |
| **NFR-04** | Independent developer clones, starts via Setup Guide, creates & resolves 1 ticket in ≤ 15 min | ✅ **Verified** | Windows 11 trial on 2026-12-03 (`docs/setup-guide.md` §9): trial 1 failed (`DEF-04`, CRLF `mvnw`); after the fix (`0a5dba9`) trial 2 reached `RESOLVED` in 73 s with 0 undocumented steps, well under the 15-minute limit. Method: Alper followed the guide step by step while his AI assistant ran the commands; the 73 s excludes a person typing them. |

---

## 3. Usability Feedback & Honest Unresolved Limitations
1. **API-First Interface (No Graphical Web UI):** The MVP exposes clean JSON REST endpoints (`POST/GET/PATCH /api/tickets`, `GET /api/dashboard`, `GET /api/health`) verified via `curl`/PowerShell and automated HTTP tests. Practical effect: IT staff without a GUI client must interact via HTTP/CLI or an API client; a web frontend is explicitly deferred outside the 6-week MVP.
2. **Synthetic Role Headers / Body Fields (No Campus SSO/LDAP):** Caller identity and role (`actorId`, `actorRole`) are passed explicitly in request payloads rather than verified via JWT/SSO (`R-09`, accepted for MVP). Practical effect: the system is suitable for local/course test environments only, not public internet exposure.
3. **Database Schema Management & Rollback (`R-06` follow-up):** The schema is still managed by Hibernate (`ddl-auto=update`). The Rollback & Recovery Rehearsal (`docs/release/rollback-rehearsal.md`) showed that rollback to `v1.0.0` and restore from a `pg_dump` backup both work, and wrote down the DB compatibility rules (a `v1.x` release may only add nullable columns or tables; back up before every upgrade). It also showed that `ddl-auto=update` only logs a failed schema change as a warning. Versioned migrations (Flyway with `ddl-auto=validate`) are proposed for after `v1.0.0`.
4. **Pending Independent Requirements Review (`R-10`):** Alper will record the instructor/peer-team independent requirements review in `docs/srs.md` §10 before final submission.
