# Rollback & Recovery Rehearsal (`v1.0.0` → faulty `v1.1.0` → `v1.0.0`)

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Buğra (Rotation 4, `IT-25`) · **Rehearsed on:** 2026-12-04 (UTC 2026-12-03, 21:10–21:15)  
**Covers:** `R-03` (rollback evidence), `R-06` (schema changes on a database with data), `SR-10` (data survives), `SR-12` (health check)

**Result: ✅ Rollback and recovery both worked.** The faulty `v1.1.0` took the app down. Rolling back to `v1.0.0` brought it back in **3 s** with all data intact. After the database volume was deleted, a restore from the pre-upgrade backup brought it back in **10 s**. The rehearsal also showed that **`/api/health` alone does not detect this kind of faulty release**, so a smoke-check script was added.

---

## 1. Setup

| Version | Image | Built from | What it is |
| :--- | :--- | :--- | :--- |
| `v1.0.0` | `soft-test:1.0.0` | Release candidate: `main` at `12a6e42` (PR #13 merged). This PR changes no application code, so the `v1.0.0` tag will point to the same application code. | The release |
| `v1.1.0` (faulty) | `soft-test:1.1.0` | The same commit plus [`v1.1.0-faulty.patch`](v1.1.0-faulty.patch), in a separate worktree. **Never merged.** | A plausible next release: it adds an intake `channel` column to tickets, declared `NOT NULL` with no default for existing rows. |

* `docker-compose.yml` now takes the image tag from `APP_VERSION` (`soft-test:${APP_VERSION:-local}`), so switching versions is one command and the database volume stays in place.
* The schema is managed by Hibernate `ddl-auto=update` (`application.properties`).

---

## 2. Procedure and Observed Results

### Phase 1: run `v1.0.0` with data, then back up
```bash
APP_VERSION=1.0.0 docker compose build app
APP_VERSION=1.0.0 docker compose up -d --no-build
# create 1 ticket and assign it (student1 → mgr1 assigns to tech1), then:
docker compose exec -T db pg_dump -U helpdesk -d helpdesk > backup-v1.0.0.sql
```
* Health `UP`, 30 seeded tickets + 1 new ticket in `ASSIGNED`: **31 tickets, 71 audit entries** in PostgreSQL.
* Backup: 22,106 bytes (plain SQL).

### Phase 2: upgrade to the faulty `v1.1.0`
```bash
APP_VERSION=1.1.0 docker compose up -d --no-build app
```
* Hibernate tried `alter table if exists tickets add column channel varchar(16) not null`. PostgreSQL rejected it: `column "channel" of relation "tickets" contains null values`.
* **Hibernate logged this only as a `WARN` and kept starting.** The next query (the seeder's ticket count) failed with `column te1_0.channel does not exist`, and the app container **exited with code 1**. Every request got no answer: an outage.
* The same image started **without** the `seed` profile shows the more dangerous variant: **`/api/health` returns `200 UP`, while `GET /api/dashboard` and `POST /api/tickets` return `500`.** A deploy gated on the health check alone would have been marked successful.
* The database was not changed: no `channel` column, still 31 tickets and 71 audit entries.

### Phase 3: roll back to `v1.0.0`
```bash
APP_VERSION=1.0.0 docker compose up -d --no-build app
scripts/smoke-check.sh
```
* Health `UP` **3 s** after the command. The seed was skipped (the database was not empty).
* Dashboard: 31 tickets. The ticket created before the upgrade was still `ASSIGNED` to `tech1`. It was then moved to `IN_PROGRESS` and `RESOLVED`, and a new ticket was created (`201`): the full flow works again. Database: 32 tickets, 73 audit entries.

### Phase 4: recovery from the backup (simulated loss of the database volume)
```bash
docker compose down -v                                   # deletes the volume: all data gone
APP_VERSION=1.0.0 docker compose up -d --wait db
docker compose exec -T db psql -v ON_ERROR_STOP=1 -U helpdesk -d helpdesk < backup-v1.0.0.sql
APP_VERSION=1.0.0 docker compose up -d --no-build app
scripts/smoke-check.sh
```
* Health `UP` **10 s** after the volume was deleted. The restore ran with `psql` exit code 0.
* Data is back to **the moment of the backup**: 31 tickets, 71 audit entries, and the test ticket is `ASSIGNED` again. The 2 transitions and the 1 ticket created after the backup (Phase 3) were lost, as expected: **data loss = everything since the last backup.**
* Smoke check passed. The dashboard benchmark on the restored database: p95 9.7 ms.

### Smoke check (`scripts/smoke-check.sh`)
```text
# v1.0.0 (restored)                    # v1.1.0 (faulty, no seed profile)
PASS  GET  /api/health (200)           PASS  GET  /api/health (200)
PASS  GET  /api/dashboard (200)        FAIL  GET  /api/dashboard (got 500, expected 200)
PASS  POST /api/tickets (201)          FAIL  POST /api/tickets (got 500, expected 201)
PASS  GET  /api/tickets/{id} (200)     FAIL  GET  /api/tickets/{id} (no id from POST)
SMOKE CHECK PASSED   (exit 0)          SMOKE CHECK FAILED   (exit 1)
```

---

## 3. Database Compatibility Notes

| Schema change in a new version | `ddl-auto=update` result | Rollback to the previous image | Rule |
| :--- | :--- | :--- | :--- |
| Add a **nullable** column | Column added | Safe: the old version ignores columns it does not map | Allowed in a minor version |
| Add a **`NOT NULL`** column with no default (this rehearsal) | `ALTER` fails on a non-empty table, logged only as `WARN`; the app then fails on the first query | Safe, because the `ALTER` never ran | Not allowed: add it nullable, back-fill, then add the constraint in a later version |
| Rename or drop a column, or tighten a type | `update` never drops or renames; the new code reads a column that does not exist | Not safe once data was written in the new shape: needs a restore from backup | Needs a versioned migration and a backup taken just before the upgrade |

* **Backward compatibility rule for `v1.x`:** a release may only add nullable columns or tables, so `v1.0.0` can always run on a database that a later `v1.x` touched.
* **Always back up before an upgrade** (Phase 1 command). The backup is the only way back from a change that rollback cannot undo, and it sets the data-loss window.

---

## 4. Rollback Runbook

1. `docker compose exec -T db pg_dump -U helpdesk -d helpdesk > backup-<old-version>.sql` before every upgrade.
2. Upgrade: `APP_VERSION=<new> docker compose up -d --no-build app`, then `scripts/smoke-check.sh`.
3. If the smoke check fails, or the app container exits: `APP_VERSION=<old> docker compose up -d --no-build app`, then `scripts/smoke-check.sh` again.
4. If the old version also fails because the data has changed: `docker compose down -v`, restore the backup (Phase 4), start the old version, run the smoke check.
5. Record the incident in `docs/defect-log.md`.

---

## 5. Findings and Follow-Ups

| # | Finding | Action |
| :--- | :--- | :--- |
| 1 | `/api/health` returns `UP` while every database-backed endpoint returns `500` | **Done:** `scripts/smoke-check.sh` checks health, dashboard, create and read. Use it after every deploy and rollback. New risk `R-16`. |
| 2 | `ddl-auto=update` logs a failed schema change as a `WARN` and starts anyway | **Proposed for after `v1.0.0`** (`R-06`): versioned migrations (Flyway) with `ddl-auto=validate`, so a schema mismatch stops startup with a clear error. Not done now because the rehearsed `v1.0.0` must be the released `v1.0.0`. |
| 3 | Rollback needs a backup taken before the upgrade | Step 1 of the runbook. |
