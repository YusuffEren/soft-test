# `NFR-01` Benchmark: Dashboard Latency

**Project:** `soft-test` — University IT Help Desk & Service Request Workflow (Topic 4)  
**Author:** Buğra (Rotation 4, `IT-25`) · **Measured on:** 2026-12-04 (UTC 2026-12-03, 21:05–21:15)  
**Requirement (`docs/03-requirements-baseline.md`):** `GET /api/dashboard` responds with a **95th-percentile latency ≤ 200 ms** under **10 concurrent requests** against **1,000 synthetic tickets** in the local Docker deployment.

**Result: ✅ Pass.** p95 was **7.6–9.0 ms** over three warm runs and **11.0 ms** on a cold start, with 0 errors. That is about 20× under the limit.

---

## 1. Method

| Item | Value |
| :--- | :--- |
| System under test | Docker Compose stack from `docs/setup-guide.md`: app image built from `main` at `12a6e42` (Java 21.0.13, Spring Boot 3.4.5) + `postgres:16-alpine` |
| Dataset | `SEED_TICKET_COUNT=1000` on an empty volume: 1,000 tickets, about 167 per status, 250 per priority, 468 overdue, 302 escalated. The script refuses to run if `totalTickets` is not 1,000. |
| Load | [`scripts/benchmark-dashboard.py`](../../scripts/benchmark-dashboard.py) (Python standard library only): 10 workers send requests back to back, so 10 requests are always in flight. 200 unmeasured warm-up requests, then 1,000 measured requests. |
| Metric | Client-side latency per request (send → full body read). p95 is the nearest-rank percentile. Any non-200 response counts as an error and fails the run. |
| Host | Apple M5 Pro laptop, macOS. Docker Desktop with Engine 29.8.0 (15 CPUs, 7.7 GiB for the VM). Load generator on the same host, over `localhost:8080`. |

How to reproduce:

```bash
docker compose down -v
SEED_TICKET_COUNT=1000 docker compose up --build -d
python3 scripts/benchmark-dashboard.py
```

Wait until `/api/health` answers before running it. The script also checks that the seed has finished: `/api/health` can answer about 1 s before the seed completes.

---

## 2. Results

| Run | Path | Warm-up | p50 (ms) | p95 (ms) | p99 (ms) | Max (ms) | Throughput | Errors | `NFR-01` |
| :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | :--- |
| 1 | `/api/dashboard` | 200 | 4.9 | **7.6** | 9.1 | 11.4 | 1,906 req/s | 0 | ✅ |
| 2 | `/api/dashboard` | 200 | 4.2 | **9.0** | 12.2 | 25.8 | 2,041 req/s | 0 | ✅ |
| 3 | `/api/dashboard` | 200 | 4.8 | **8.7** | 13.1 | 35.0 | 1,833 req/s | 0 | ✅ |
| Filtered | `/api/dashboard?status=OPEN&priority=CRITICAL` | 200 | 4.2 | **5.9** | 8.1 | 10.6 | 2,250 req/s | 0 | ✅ |
| Cold start | `/api/dashboard`, right after `docker compose restart app` | 0 | 5.6 | **11.0** | 22.0 | 95.8 | 1,399 req/s | 0 | ✅ |

Raw output of run 1:

```text
Endpoint        : GET http://localhost:8080/api/dashboard
Dataset         : 1000 tickets
Load            : 1000 requests, 10 concurrent, 200 warm-up
Successful      : 1000   errors: 0
Throughput      : 1906.1 req/s over 0.52 s
Latency (ms)    : min 3.1 | mean 5.2 | p50 4.9 | p95 7.6 | p99 9.1 | max 11.4
NFR-01 (p95 <= 200 ms, 0 errors): PASS
```

### 2.1 Headroom (`R-12`)
The dashboard loads every ticket (`JpaTicketRepository.findAll()`) and counts in Java (`ServiceDashboardService`), so the cost grows with the number of tickets. `R-12` asked whether this is fast enough on PostgreSQL. To see the trend, the same benchmark ran once more on **10,000 tickets** (10× the requirement):

| Dataset | p50 (ms) | p95 (ms) | p99 (ms) | Throughput |
| :--- | ---: | ---: | ---: | ---: |
| 1,000 tickets (run 1) | 4.9 | 7.6 | 9.1 | 1,906 req/s |
| 10,000 tickets | 23.8 | **32.9** | 38.3 | 406 req/s |

Latency grows roughly linearly, and at 10× the data p95 is still about 6× under the limit. Grouped `COUNT` queries are therefore **not needed for `NFR-01`**. They become worth doing if the dataset grows past about 50,000 tickets, which is far outside the course scope.

---

## 3. Limits of This Measurement
* **Same machine:** the load generator and the stack share one laptop, so the numbers include no real network. They match the requirement's "local Docker deployment" wording, but they are not production numbers.
* **One machine, one day:** the runs were not repeated on another OS. A slower laptop would add some milliseconds, but the 20× margin leaves room for that.
* **Read-only load:** the benchmark measures the dashboard alone, without concurrent writes. Writes take row locks only on the tickets they change, and the dashboard reads without locks, so this is not expected to change the result. It was not measured.
