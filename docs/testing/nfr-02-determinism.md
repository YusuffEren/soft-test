# `NFR-02` Determinism Check: 10 Consecutive Domain Unit Test Runs

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Yusuf (`IT-26`) · **Measured on:** 2026-12-06 (`origin/main` at `1ca8a05`)  
**Requirement (`docs/03-requirements-baseline.md`):** All SLA deadline and state-machine unit tests **shall** execute with **0% flakiness across 10 consecutive runs** regardless of host timezone by using an injected UTC `java.time.Clock`.

**Result: ✅ Pass.** 10/10 consecutive runs exited `0` (`59/59` domain unit tests per run = **590 test executions**, **0 failures**, **0 errors**, **0 skipped**) on a `UTC+03:00` (`Turkey Standard Time`) Windows 11 host.

---

## 1. Environment & Command
* **Host OS & Timezone:** Windows 11, `Turkey Standard Time` (`BaseUtcOffset: +03:00:00` — non-UTC host verifying timezone independence)
* **JDK / Target:** OpenJDK 25 compiling and running with `--release 21`
* **Suites Executed (`edu.university.helpdesk.domain.*Test`, 59 tests per run):**
  * `SlaEvaluationTest` (11 tests — SLA boundaries & `CR-01` escalation)
  * `TicketLifecycleTest` (11 tests — state machine & role permissions)
  * `TicketCreationTest` (9 tests — validation & `SR-08` deadlines for all 4 priorities)
  * `TicketReopenLimitTest` (7 tests — `SR-07` reopen boundaries)
  * `TicketAuditTrailTest` (7 tests — `SR-10` transition audit recording)
  * `ServiceDashboardTest` (7 tests — `SR-11` counts, overdue & escalation filters)
  * `InputLengthLimitTest` (5 tests — `CR-02` note/userId length limits)
  * `TicketRehydrateTest` (2 tests — persistence rehydration invariants)
* **Command:**
  ```powershell
  for ($i = 1; $i -le 10; $i++) {
      .\mvnw.cmd --batch-mode test "-Dtest=edu.university.helpdesk.domain.*Test"
  }
  ```

---

## 2. Recorded Output (10 Consecutive Runs)
```text
Id            : Turkey Standard Time
BaseUtcOffset : 03:00:00

Run #01: exit=0 | time=51.88s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #02: exit=0 | time=12.89s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #03: exit=0 | time=13.93s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #04: exit=0 | time=12.59s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #05: exit=0 | time=12.24s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #06: exit=0 | time=12.65s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #07: exit=0 | time=13.17s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #08: exit=0 | time=13.34s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #09: exit=0 | time=12.53s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
Run #10: exit=0 | time=12.56s | [INFO] Tests run: 59, Failures: 0, Errors: 0, Skipped: 0
```
*(Run #01 included initial Maven metadata check after `git pull`; warm runs #02–#10 completed in 12.2–13.9 s each.)*
