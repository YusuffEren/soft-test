# Setup Guide: Local Test Deployment (`IT-22`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Buğra  
**Verifies:** `NFR-04`. A developer other than the author starts the system with synthetic seed data using only this guide, then creates and resolves 1 ticket in **≤ 15 minutes** with **0 undocumented manual steps**.  
**Stack started:** the help desk app (Java 21, Spring Boot) + PostgreSQL 16 + 30 synthetic tickets, all in Docker Compose.

> Follow the steps in order and do not skip any. If something does not match what this guide says, write it down: that is a finding for the Independent Setup Trial (`NFR-04`).

---

## 1. Prerequisites (check once)

| Tool | Version | Check command | Expected |
| :--- | :--- | :--- | :--- |
| Git | any recent | `git --version` | `git version …` |
| Docker Desktop (or Docker Engine + Compose v2) | Engine 24+ | `docker compose version` | `Docker Compose version v2…` |
| Free port | `8080` | macOS/Linux: `lsof -i :8080` · Windows: `netstat -ano \| findstr :8080` | no output |

* Docker Desktop must be **running**: the whale icon is steady and `docker info` prints a `Server Version`.
* You do **not** need Java or Maven installed to run the system. The image builds the app inside Docker. Java 21 is only needed to run the test suite (§6).
* If port `8080` is taken, add `APP_PORT=8081` in front of the `docker compose up` command in §3 and use that port in every URL below.

---

## 2. Get the Code

```bash
git clone https://github.com/YusuffEren/soft-test.git
cd soft-test
```

---

## 3. Start the System

```bash
docker compose up --build -d
```

* **First run:** about 1–3 minutes, because it downloads base images and Maven dependencies. The author's measured first start was **82 s** on an Apple Silicon laptop.
* **Later runs:** a few seconds.
* Compose starts PostgreSQL first, waits until it is healthy, then starts the app with the `seed` profile. The seed loads **30 synthetic tickets** in every status (some overdue and escalated). It only runs on an empty database, so restarts never duplicate data.

**Wait until the app is ready.** Repeat this command until it prints the JSON below (usually 10–20 s after `up` returns):

```bash
curl -s http://localhost:8080/api/health
```

Expected: `{"service":"soft-test","status":"UP"}`

> **Windows PowerShell:** the `curl` commands in §4 are for macOS/Linux shells (or Git Bash). In PowerShell, `curl.exe` can drop the double quotes inside the JSON, so use the PowerShell block in §4.7 instead. For the health check, run `Invoke-RestMethod http://localhost:8080/api/health`.

---

## 4. Smoke Test: Create and Resolve 1 Ticket

**4.1 Look at the seeded dashboard**

```bash
curl -s http://localhost:8080/api/dashboard
```

Expected: `"totalTickets":30`, with 5 tickets in each status.

**4.2 Create a ticket as `student1`**

```bash
curl -s -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"title":"Lab PC fails to boot","description":"PC #12 in Lab C shows a blue screen on startup","category":"HARDWARE","priority":"MEDIUM","requesterId":"student1"}'
```

Expected: `"status":"OPEN"`. **Copy the `"id"` value**; it is used as `<ID>` below.

**4.3 Manager assigns it to `tech1`**

```bash
curl -s -X PATCH http://localhost:8080/api/tickets/<ID>/status \
  -H "Content-Type: application/json" \
  -d '{"targetStatus":"ASSIGNED","actorId":"mgr1","actorRole":"MANAGER","assigneeId":"tech1"}'
```

Expected: `"status":"ASSIGNED"`

**4.4 `tech1` starts work**

```bash
curl -s -X PATCH http://localhost:8080/api/tickets/<ID>/status \
  -H "Content-Type: application/json" \
  -d '{"targetStatus":"IN_PROGRESS","actorId":"tech1","actorRole":"TECHNICIAN"}'
```

Expected: `"status":"IN_PROGRESS"`

**4.5 `tech1` resolves it** (the note must be at least 10 characters)

```bash
curl -s -X PATCH http://localhost:8080/api/tickets/<ID>/status \
  -H "Content-Type: application/json" \
  -d '{"targetStatus":"RESOLVED","actorId":"tech1","actorRole":"TECHNICIAN","note":"Reimaged the disk and verified a clean boot"}'
```

Expected: `"status":"RESOLVED"` and a `"resolvedAt"` timestamp. **The NFR-04 task is complete.**

**4.6 (Optional) See an error response**

```bash
curl -s -X PATCH http://localhost:8080/api/tickets/<ID>/status \
  -H "Content-Type: application/json" \
  -d '{"targetStatus":"REOPENED","actorId":"student2","actorRole":"REQUESTER"}'
```

Expected: `{"code":"UNAUTHORIZED_TRANSITION",…}`, because only the ticket owner may reopen it.

**4.7 Windows PowerShell: same steps 4.1–4.5**

```powershell
$api = "http://localhost:8080/api"
Invoke-RestMethod "$api/dashboard"
$t = Invoke-RestMethod -Method Post "$api/tickets" -ContentType "application/json" -Body (@{
    title = "Lab PC fails to boot"; description = "PC #12 in Lab C shows a blue screen on startup"
    category = "HARDWARE"; priority = "MEDIUM"; requesterId = "student1" } | ConvertTo-Json)
$id = $t.id
function Set-Status($body) { Invoke-RestMethod -Method Patch "$api/tickets/$id/status" -ContentType "application/json" -Body ($body | ConvertTo-Json) }
Set-Status @{ targetStatus = "ASSIGNED"; actorId = "mgr1"; actorRole = "MANAGER"; assigneeId = "tech1" }
Set-Status @{ targetStatus = "IN_PROGRESS"; actorId = "tech1"; actorRole = "TECHNICIAN" }
Set-Status @{ targetStatus = "RESOLVED"; actorId = "tech1"; actorRole = "TECHNICIAN"; note = "Reimaged the disk and verified a clean boot" }
```

Expected: the last command prints a ticket with `status : RESOLVED`. *(Confirmed on Windows 11 in the `NFR-04` trial on 2026-12-03, see §9.)*

---

## 5. Stop, Restart, Reset

| Goal | Command | Data |
| :--- | :--- | :--- |
| Stop | `docker compose down` | **kept** (volume `soft-test_db-data`) |
| Start again | `docker compose up -d` | kept; seed is skipped |
| Logs | `docker compose logs -f app` | — |
| Start from a clean database | `docker compose down -v` then `docker compose up --build -d` | **deleted**, then re-seeded |
| Check a deploy (health, dashboard, create, read) | `scripts/smoke-check.sh` (Git Bash on Windows) | adds 1 smoke ticket |
| Run a specific image version / roll back | `APP_VERSION=1.0.0 docker compose up -d --no-build app` (see `docs/release/rollback-rehearsal.md`) | kept |
| Different seed size (e.g. 1,000 tickets for the `NFR-01` benchmark) | `docker compose down -v` then `SEED_TICKET_COUNT=1000 docker compose up -d` (PowerShell: `$env:SEED_TICKET_COUNT=1000; docker compose up -d`) | re-seeded with the new count |

---

## 6. Run the Automated Tests (Developers)

Requires **JDK 21** (CI uses Temurin 21) and a running Docker daemon.

```bash
./mvnw clean verify          # Windows: .\mvnw.cmd clean verify
```

* Runs the unit, REST, H2 and **PostgreSQL** (Testcontainers) integration tests and the **3 acceptance tests** (Scenarios 1–3), then enforces the `OR-02` coverage gate.
* Without Docker, the PostgreSQL and acceptance tests are **skipped** (shown as `Skipped` in the summary). CI fails if that happens there.
* A newer local JDK (e.g. 25/26) also works, but JaCoCo prints harmless warnings about JDK classes (risk `R-05`).

---

## 7. Troubleshooting

| Symptom | Cause | Fix |
| :--- | :--- | :--- |
| `Cannot connect to the Docker daemon` | Docker Desktop not running | Start Docker Desktop, wait for `docker info` to work, retry §3. |
| `Bind for 0.0.0.0:8080 failed: port is already allocated` | Another program uses 8080 | `docker compose down`, then `APP_PORT=8081 docker compose up -d` and use port 8081. |
| `/api/health` gives no answer for > 1 min | App still starting or crashed | `docker compose logs app`; look for `Started HelpDeskApplication` or an exception. |
| `"code":"VALIDATION_ERROR"` on create | A field is outside the rules (title 3–120 characters, description 10–1000, valid category and priority) | Fix the JSON; the message names the field. |
| `docker compose up --build` fails with `/bin/sh: 1: ./mvnw: not found` (exit code 127) | Windows clone made before `0a5dba9`: Git for Windows (`core.autocrlf=true`) checked `mvnw` out with CRLF line endings (`DEF-04`) | Pull the latest code (`.gitattributes` keeps `mvnw` in LF and the `Dockerfile` strips CR), or clone again, then retry §3. |
| Tests show `Skipped` for `*Postgres*` / `*AcceptanceTest` | Docker not reachable from the tests | Start Docker; on Docker Engine 29+, Testcontainers must be ≥ 1.21.4 (already set in `pom.xml`). |

---

## 8. What Is Running (Reference)

| Service | Image | Reachable at | Notes |
| :--- | :--- | :--- | :--- |
| `app` | `soft-test:local` (built from `Dockerfile`) | `http://localhost:8080` | Non-root user; profile `seed`; `SEED_TICKET_COUNT` (default 30) |
| `db` | `postgres:16-alpine` | Compose network only (`db:5432`, no host port) | Local **trust** authentication: no password is stored in the repository. The database is not published to the host and holds synthetic data only. Do not reuse this setup outside a local machine (see risk `R-09`). |

Endpoints: `POST /api/tickets` · `GET /api/tickets/{id}` · `PATCH /api/tickets/{id}/status` · `GET /api/dashboard?status=&priority=` · `GET /api/health`. Synthetic users: `student1..5` (`REQUESTER`), `tech1..3` (`TECHNICIAN`), `mgr1` (`MANAGER`).

---

## 9. Timing Log (`NFR-04`)

| Date | Who | Machine | Clean clone → `RESOLVED` | Undocumented steps | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 2026-12-02 | Buğra (author) | macOS, Apple Silicon, Docker 29.8 | `up` → healthy in 82 s; smoke test steps < 1 min | 0 | Author run, not an independent trial. Restarting `app` kept all data (31 tickets) and skipped the seed. |
| 2026-12-03 | Alper (trial 1) | Windows 11 Pro, Git for Windows 2.49 (default `core.autocrlf=true`), Docker Desktop 4.64 / Engine 29.2 | **Failed** at §3 after 43 s: `docker compose up --build` stopped with `./mvnw: not found` (exit 127) | — | Clone of `main` at `7209a89`. Root cause: CRLF `mvnw` (`DEF-04`). Fixed in `0a5dba9` (`.gitattributes` + `Dockerfile`). Commands were executed by Alper's AI assistant (Claude Code) on Alper's machine while Alper watched, following the guide verbatim, so the time excludes a person reading and typing. |
| 2026-12-03 | Alper (trial 2) | Same machine | **73 s** total: clone 1 s; `up --build` returned after 65 s; health `UP` 6 s later; §4.7 PowerShell block to `RESOLVED` in about 1 s | 0 | Clone of `feat/IT-24-setup-trial-and-pi2` at `0a5dba9` (the fix was not on `main` yet). Dashboard showed 30 seeded tickets, 5 per status. The JDK base image was already cached from trial 1, so a first run without any cache will take longer. Commands were executed by Alper's AI assistant (Claude Code) on Alper's machine while Alper watched, following the guide verbatim, so the time excludes a person reading and typing. |
