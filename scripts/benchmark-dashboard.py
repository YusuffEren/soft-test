#!/usr/bin/env python3
"""NFR-01 benchmark: p95 latency of GET /api/dashboard under concurrent load.

Requirement (docs/03-requirements-baseline.md, NFR-01): p95 <= 200 ms with 10 concurrent requests
against 1,000 synthetic tickets. Start the stack first:

    docker compose down -v
    SEED_TICKET_COUNT=1000 docker compose up --build -d

Then run (Python 3.9+, standard library only):

    python3 scripts/benchmark-dashboard.py

Exit code: 0 = p95 within the limit, 1 = limit exceeded or errors, 2 = wrong dataset / app not reachable.
"""
import argparse
import json
import math
import statistics
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor


def fetch(url, timeout):
    start = time.perf_counter()
    with urllib.request.urlopen(url, timeout=timeout) as response:
        response.read()
        status = response.status
    return (time.perf_counter() - start) * 1000.0, status


def percentile(sorted_values, p):
    """Nearest-rank percentile (no interpolation): the smallest value with at least p% of samples at or below it."""
    rank = max(1, math.ceil(p / 100.0 * len(sorted_values)))
    return sorted_values[rank - 1]


def run(url, total, concurrency, timeout):
    """Each of `concurrency` workers sends requests back to back, so `concurrency` requests are always in flight."""
    per_worker = [total // concurrency + (1 if i < total % concurrency else 0) for i in range(concurrency)]

    def worker(count):
        samples, errors = [], 0
        for _ in range(count):
            try:
                ms, status = fetch(url, timeout)
                if status == 200:
                    samples.append(ms)
                else:
                    errors += 1
            except (urllib.error.URLError, OSError):
                errors += 1
        return samples, errors

    started = time.perf_counter()
    with ThreadPoolExecutor(max_workers=concurrency) as pool:
        results = list(pool.map(worker, per_worker))
    elapsed = time.perf_counter() - started
    samples = sorted(ms for worker_samples, _ in results for ms in worker_samples)
    errors = sum(e for _, e in results)
    return samples, errors, elapsed


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--path", default="/api/dashboard", help="endpoint to measure (query string allowed)")
    parser.add_argument("--requests", type=int, default=1000, help="measured requests (default 1000)")
    parser.add_argument("--concurrency", type=int, default=10, help="requests in flight (NFR-01: 10)")
    parser.add_argument("--warmup", type=int, default=200, help="unmeasured requests first (JIT, connection pool)")
    parser.add_argument("--expected-tickets", type=int, default=1000, help="required dataset size (NFR-01: 1000); 0 skips the check")
    parser.add_argument("--p95-limit-ms", type=float, default=200.0)
    parser.add_argument("--timeout", type=float, default=10.0, help="per-request timeout in seconds")
    args = parser.parse_args()

    url = args.base_url.rstrip("/") + args.path
    try:
        with urllib.request.urlopen(args.base_url.rstrip("/") + "/api/dashboard", timeout=args.timeout) as r:
            total_tickets = json.load(r)["totalTickets"]
    except (urllib.error.URLError, OSError, KeyError, ValueError) as e:
        print(f"Cannot read the dashboard at {args.base_url}: {e}", file=sys.stderr)
        return 2
    if args.expected_tickets and total_tickets != args.expected_tickets:
        print(f"Dataset has {total_tickets} tickets, expected {args.expected_tickets}. "
              f"Re-seed: docker compose down -v && SEED_TICKET_COUNT={args.expected_tickets} docker compose up -d",
              file=sys.stderr)
        return 2

    run(url, args.warmup, args.concurrency, args.timeout)
    samples, errors, elapsed = run(url, args.requests, args.concurrency, args.timeout)
    if not samples:
        print("No successful requests.", file=sys.stderr)
        return 1

    p95 = percentile(samples, 95)
    print(f"Endpoint        : GET {url}")
    print(f"Dataset         : {total_tickets} tickets")
    print(f"Load            : {args.requests} requests, {args.concurrency} concurrent, {args.warmup} warm-up")
    print(f"Successful      : {len(samples)}   errors: {errors}")
    print(f"Throughput      : {len(samples) / elapsed:.1f} req/s over {elapsed:.2f} s")
    print(f"Latency (ms)    : min {samples[0]:.1f} | mean {statistics.fmean(samples):.1f} | "
          f"p50 {percentile(samples, 50):.1f} | p95 {p95:.1f} | p99 {percentile(samples, 99):.1f} | max {samples[-1]:.1f}")
    passed = errors == 0 and p95 <= args.p95_limit_ms
    print(f"NFR-01 (p95 <= {args.p95_limit_ms:.0f} ms, 0 errors): {'PASS' if passed else 'FAIL'}")
    return 0 if passed else 1


if __name__ == "__main__":
    sys.exit(main())
