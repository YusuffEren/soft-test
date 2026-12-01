# CI Fail & Fix Evidence

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Buğra (CI/CD owner)  
**Date:** 2026-12-01 (Week 2, ahead of the Week 3 plan)  
**Pipeline:** [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) (`CI Build and Test` → job `build-and-test`, JDK 21, `./mvnw --batch-mode clean verify`)  
**Pull Request:** [#8](https://github.com/YusuffEren/soft-test/pull/8), branch `ci/controlled-coverage-gate-failure`  
**Linked rules:** `OR-01` (PRs must pass all CI checks), `OR-02` (core domain ≥ 80% JaCoCo line coverage)

---

## 0. Why This Is a Controlled Failure

> ⚠️ **This failure was intentional.** It is labeled as a controlled experiment, as the course guide allows.

All 16 GitHub Actions runs before this experiment (2026-11-30 to 2026-12-01, PRs #1–#7 and every push to `main`) were green, so there was no genuine failure to record. Instead of waiting for one, the experiment was combined with a real pipeline improvement:

* **Gap found:** `OR-02` requires ≥ 80% line coverage on the core domain, but the pipeline only *generated* a JaCoCo report and never *checked* it. Coverage could drop to 0% and CI would still pass, so `OR-01` ("pass all CI checks") said nothing about coverage.
* **Improvement:** add a JaCoCo `check` goal (`coverage-gate`) bound to `verify`, so CI fails when the rule is broken.
* **Why fail it on purpose:** a quality gate that has never failed is unproven. Setting the minimum just above the real coverage shows that the gate actually turns the pipeline red and blocks the PR. Restoring the real threshold then shows the recovery.

---

## 1. Failed Run

| Field | Value |
| :--- | :--- |
| **Commit** | `77c93f8` — `CI [CONTROLLED FAILURE]: Add OR-02 JaCoCo coverage gate with minimum deliberately set to 0.99` |
| **Run** | [Actions run 46692442444](https://github.com/YusuffEren/soft-test/actions/runs/46692442444) (started 2026-12-01 16:32:37 UTC) |
| **Result** | ❌ `build-and-test` failed at the `Build, Run JUnit 5 Tests, and Generate JaCoCo Report` step |
| **Change** | `pom.xml`: new `jacoco-maven-plugin` execution `coverage-gate` (`check` goal, rule on `PACKAGE` `edu.university.helpdesk.domain*` / `service*`, `LINE` `COVEREDRATIO` minimum **0.99**) |

**Captured CI log (excerpt):**
```text
2026-12-01T16:33:03Z [INFO] Tests run: 41, Failures: 0, Errors: 0, Skipped: 0
2026-12-01T16:33:04Z [WARNING] Rule violated for package edu.university.helpdesk.domain: lines covered ratio is 0.97, but expected minimum is 0.99
2026-12-01T16:33:04Z [ERROR] BUILD FAILURE
2026-12-01T16:33:04Z [ERROR] Failed to execute goal org.jacoco:jacoco-maven-plugin:0.8.13:check (coverage-gate) on project soft-test: Coverage checks have not been met. See log for details. -> [Help 1]
2026-12-01T16:33:04Z ##[error]Process completed with exit code 1.
```

**Observation:** all 41 tests passed. The build failed only because of the coverage rule, which shows the gate is independent of test results.

---

## 2. Root Cause Analysis

| Question | Answer |
| :--- | :--- |
| **What failed?** | The `jacoco:check` goal (`coverage-gate`) in the `verify` phase. |
| **Why?** | Real line coverage of `edu.university.helpdesk.domain` is **192 / 196 = 97.96%** (JaCoCo rounds to 0.97 in the message). The configured minimum was **0.99**. |
| **Why was the minimum 0.99?** | Set deliberately for this controlled experiment (§0). In a real project the same failure would come from a mistyped threshold, or from a PR that adds domain code without tests. |
| **Was any code wrong?** | No. 41/41 tests passed. The defect was in the pipeline configuration (`pom.xml`), not in the application. |
| **Impact** | PR #8 showed a red `build-and-test` check. Under `OR-01` it could not be merged until CI passed. |

---

## 3. Corrective Fix

| Field | Value |
| :--- | :--- |
| **Commit** | `16d11f6` — `CI [FIX]: Set OR-02 coverage gate minimum to the required 0.80` |
| **Change** | `pom.xml`: `<minimum>0.99</minimum>` → `<minimum>0.80</minimum>` (the `OR-02` value); experiment comment removed |
| **Run** | [Actions run 46692505424](https://github.com/YusuffEren/soft-test/actions/runs/46692505424) (finished 2026-12-01 16:33:36 UTC) |
| **Result** | ✅ `build-and-test` passed |

**Captured CI log (excerpt):**
```text
2026-12-01T16:33:27Z [INFO] Tests run: 41, Failures: 0, Errors: 0, Skipped: 0
2026-12-01T16:33:29Z [INFO] All coverage checks have been met.
2026-12-01T16:33:29Z [INFO] BUILD SUCCESS
```

**Local reproduction (both states):**
```text
# minimum 0.99 (77c93f8)
[INFO] Tests run: 41, Failures: 0, Errors: 0, Skipped: 0
[WARNING] Rule violated for package edu.university.helpdesk.domain: lines covered ratio is 0.97, but expected minimum is 0.99
[ERROR] BUILD FAILURE

# minimum 0.80 (16d11f6)
[INFO] Tests run: 41, Failures: 0, Errors: 0, Skipped: 0
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS
```

---

## 4. Outcome & Follow-ups

* **Lasting improvement:** the `OR-02` coverage gate now runs in CI on every PR and every push to `main`. A PR that drops domain line coverage below 80% fails `build-and-test`.
* **Time to recovery:** **about 1 minute** (16:32:37 → 16:33:36 UTC) from the failed run starting to the green run finishing. This is short because the fix was known in advance (controlled experiment). A genuine failure would also include diagnosis time.
* **Follow-ups:**
  * When the `service` package and the JPA adapters arrive, check whether the gate's package list needs updating (`OR-02` names `domain.*` and `service.*`; both are already included).
  * Make `build-and-test` a **required status check** on `main` (risk `R-13` in [`risk-register.md`](risk-register.md)). Without branch protection, a red check warns but does not technically block a merge.
  * Record the next genuine CI failure here as well, using the same Failed run → Root cause → Fix structure.
