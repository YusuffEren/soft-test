# Responsible AI Usage & Dependency / License Log (`IT-24`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Alper (Rotation 4) · **Last updated:** 2026-12-03  
**Scope:** (1) how AI tools were used to produce project artifacts and how their output was checked; (2) the principal third-party components (direct dependencies and key transitive ones) that the build, the container images and the CI pipeline use, with their licenses.

---

## 1. Responsible AI Usage

### 1.1 Rules
Alper follows these rules for his own work. They are **proposed for the whole team**; Yusuf and Buğra confirm or amend them when they fill in their rows in §1.2.

1. **A team member owns every change.** AI output is a draft. The member who commits or posts it reviews it, runs the build, and is accountable for it in the defense.
2. **Verify by execution.** AI-assisted code, tests and figures are checked with `mvnw clean verify` (tests + `OR-02` coverage gate) and in GitHub Actions before they are reported. Counts and coverage numbers in documents come from real Surefire, JaCoCo or CI output.
3. **No fabricated evidence.** AI is not used to invent review findings, client decisions, timings or test results. That is why `docs/srs.md` §10 (Independent Requirements Review), `CONF-03` stay *pending* until they really happen. The `NFR-04` trial did happen: Alper followed the guide while the assistant ran the commands, and `docs/client-acceptance.md` states this method next to the result.
4. **Outward actions need the member's approval.** Posting a review, merging, pushing and opening PRs happen only after the member explicitly approves each action.
   * *Deviation recorded (Rotation 4):* while preparing Alper's PR #12 review, the assistant re-ran two CI jobs that had failed on a Maven download error and posted a one-line correction to a test count in the already-approved review, without asking first. Both were reported to Alper afterwards.
5. **Disclosure in Git history.** Commits made with AI assistance carry a `Co-Authored-By:` trailer naming the model.
6. **No secrets or personal data in prompts.** The project uses only synthetic data (`student1`, `tech1`, `mgr1`, seeded tickets).

### 1.2 Usage Record

| Member | Tool | Used for | How the output was checked |
| :--- | :--- | :--- | :--- |
| **Alper** | Claude Code (Anthropic, model "Claude Opus 5.5") | Drafting peer reviews of PR #4, #7, #9 and #12 (Alper approved each before posting); TDD #5 audit trail (`IT-14`); JPA persistence adapters and 4 integration tests (`IT-21`); fault injection run; SRS v1.0–v1.2, class diagram, Process Improvement #2 and this log; running the `NFR-04` setup trial commands on Alper's Windows machine while Alper watched, and the `DEF-04` fix | Local `mvnw clean verify` on every change (latest local run without Docker: 82 tests executed, 7 Docker-backed tests skipped, domain line coverage 247/250 = 98.8%); green CI before merge (CI run `46925637345` on the same code: 89/89 executed, 0 skipped); sanity checks such as removing `@Version` to confirm the tests fail, and running the CI guard against a build with skipped tests; every review point re-checked against the code or CI logs (one count in the PR #12 review was wrong and was corrected in a follow-up comment) |
| **Buğra** | Claude Code (Anthropic, model "Claude Opus 5.5"), Claude desktop app | Drafting peer reviews of PR #2, #5, #10 and #13 (Buğra approved each before posting); TDD #3 reopen limit (`IT-16`); REST API, sequence diagrams and TDD #6 dashboard (`IT-17`); risk register (`IT-09`); `OR-02` coverage gate and the controlled CI fail & fix (PR #8); Docker Compose, PostgreSQL tests, acceptance tests, seeder and setup guide (`IT-22`) with the `DEF-01`..`DEF-03` fixes; `NFR-01` benchmark script, rollback rehearsal and smoke check (`IT-25`) | Local `mvnw clean verify` with Docker running on every change (89/89 executed, 0 skipped in `IT-22`), plus green CI before each merge. Defects were reproduced first: `DEF-01` with a RED commit before the fix, `DEF-03` by reading the Surefire skip counts. Docker work was checked by really running it (`docker compose up`, the curl smoke test, a restart that kept the data). The benchmark and rollback numbers in `IT-25` are copied from the script and command output, not estimated. Buğra approved each push, PR and merge. |
| **Yusuf** | *To be filled in by Yusuf* | | |

### 1.3 What the Git History Shows (`origin/main` at `4fc9108`)

| Git author name | Commits | With an AI `Co-Authored-By` trailer |
| :--- | ---: | ---: |
| Alper Tekin | 19 | 12 |
| Buğra | 19 | 19 |
| Buğra Uzun | 3 | 0 |
| Yusuf Eren Bozkurt | 22 | 0 |

Alper's 7 commits without a trailer are 3 GitHub merge commits (PR #4, #7, #9) and the 4 `IT-13` TDD #2 commits (`f79d11c`, `58a4e7e`, `d1c04d5`, `1ff3810`); Alper states that `IT-13` was done without AI assistance. All 31 trailers name `Claude Opus 5.5 <noreply@anthropic.com>`. A missing trailer does not prove that no AI was used, and a trailer does not say how much of the commit is AI-written; §1.2 is the authoritative description for each member.

Command used: `git log origin/main --format='%an|%(trailers:key=Co-Authored-By,valueonly)'`.

---

## 2. Dependency & License Log

The tables list the direct dependencies and the main transitive libraries, not every transitive JAR; the full list comes from `mvnw dependency:list`. Versions are the ones Maven resolves (`mvnw dependency:list`, Spring Boot parent `3.4.5`). Licenses are taken from each artifact's published POM in the local Maven repository (`~/.m2`), or its parent POM where the artifact's own POM has none.

### 2.1 Runtime (shipped in the application JAR / Docker image)

| Component | Version | Used for | License |
| :--- | :--- | :--- | :--- |
| Spring Boot (`spring-boot-starter-web`, `-data-jpa`, `-validation`, `-actuator`) | 3.4.5 | Web layer, DI, configuration, JPA integration | Apache-2.0 |
| Spring Framework (`spring-core` and modules) | 6.2.6 | Core framework | Apache-2.0 |
| Hibernate ORM (`hibernate-core`) | 6.6.13.Final | JPA provider | LGPL-2.1-or-later |
| Jakarta Persistence API | 3.1.0 | JPA annotations | EPL-2.0 / EDL-1.0 |
| Apache Tomcat (embedded) | 10.1.40 | HTTP server | Apache-2.0 |
| Jackson Databind | 2.18.3 | JSON | Apache-2.0 |
| Logback Classic | 1.5.18 | Logging | EPL-1.0 / LGPL-2.1 (dual) |
| H2 Database | 2.3.232 | Default embedded database | MPL-2.0 / EPL-1.0 (dual) |
| PostgreSQL JDBC Driver | 42.7.5 | PostgreSQL connection | BSD-2-Clause |

### 2.2 Test and Build Only (not shipped)

| Component | Version | Used for | License |
| :--- | :--- | :--- | :--- |
| JUnit Jupiter | 5.11.4 | Unit and integration tests | EPL-2.0 |
| AssertJ | 3.26.3 | Assertions | Apache-2.0 |
| Mockito | 5.14.2 | Test doubles | MIT |
| Spring Boot Test (`spring-boot-starter-test`) | 3.4.5 | `@SpringBootTest`, MockMvc | Apache-2.0 |
| Testcontainers (`testcontainers`, `postgresql`, `junit-jupiter`) | 1.21.4 | PostgreSQL 16 integration and acceptance tests | MIT |
| JaCoCo Maven Plugin | 0.8.13 | Coverage report and `OR-02` gate | EPL-2.0 |
| Maven Wrapper / Apache Maven | 3.3.4 / 3.10.2 | Build | Apache-2.0 |

### 2.3 Container Images and CI Actions

| Component | Tag | Used for | License |
| :--- | :--- | :--- | :--- |
| `eclipse-temurin` | `21-jdk` (build stage), `21-jre` (runtime) | Java runtime in the Docker image | GPL-2.0 with Classpath Exception (OpenJDK) |
| `postgres` | `16-alpine` | Database in Docker Compose and Testcontainers | PostgreSQL License |
| GitHub Actions `actions/checkout`, `actions/setup-java`, `actions/upload-artifact` | `v4` | CI pipeline | MIT |

Licenses in §2.3 come from the projects' published license statements, not from the Maven POMs.

### 2.4 License Assessment
* **No license conflict for this project.** The project is a course submission and is not distributed commercially. All dependencies are permissive (Apache-2.0, MIT, BSD, PostgreSQL License) or weak copyleft (EPL, MPL, LGPL).
* **Weak-copyleft components are used unmodified, as separate libraries:** Hibernate (LGPL-2.1), Logback (EPL/LGPL), H2 (MPL/EPL), JUnit and JaCoCo (EPL-2.0). Their obligations apply only if we modified and redistributed them, which we do not.
* **Docker image:** the runtime image contains the OpenJDK runtime (GPL-2.0 with Classpath Exception). The Classpath Exception allows running our application on it without affecting the application's license.
* **Watch item:** if the project were ever distributed outside the course, ship the third-party license notices with the JAR and image (for example with a license-report plugin).
