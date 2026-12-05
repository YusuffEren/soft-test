#!/bin/sh
# Post-deploy smoke check (rollback rehearsal, docs/release/rollback-rehearsal.md).
# /api/health alone is not enough: in the rehearsal the faulty v1.1.0 answered health UP while every
# database-backed endpoint returned 500. This check also reads and writes through the database.
#
# Usage: scripts/smoke-check.sh [base-url]        (default http://localhost:8080)
# Exit code 0 = all checks passed, 1 = at least one failed. Leaves 1 OPEN smoke ticket behind (synthetic data).
BASE="${1:-http://localhost:8080}"
fail=0
tmp=$(mktemp)

check() { # name, expected HTTP code, curl args...
    name="$1"; expected="$2"; shift 2
    code=$(curl -s -o "$tmp" -w '%{http_code}' --max-time 10 "$@")
    if [ "$code" = "$expected" ]; then echo "PASS  $name ($code)"; else echo "FAIL  $name (got $code, expected $expected)"; fail=1; fi
}

check "GET  /api/health"     200 "$BASE/api/health"
grep -q '"UP"' "$tmp" 2>/dev/null || { echo "FAIL  health status is not UP"; fail=1; }
check "GET  /api/dashboard"  200 "$BASE/api/dashboard"
check "POST /api/tickets"    201 -X POST "$BASE/api/tickets" -H 'Content-Type: application/json' \
    -d '{"title":"Smoke check ticket","description":"Created by scripts/smoke-check.sh after a deploy","category":"SOFTWARE","priority":"LOW","requesterId":"student1"}'
id=$(sed -n 's/.*"id":"\([^"]*\)".*/\1/p' "$tmp" 2>/dev/null)
if [ -n "$id" ]; then
    check "GET  /api/tickets/{id}" 200 "$BASE/api/tickets/$id"
else
    echo "FAIL  GET  /api/tickets/{id} (no id from POST)"; fail=1
fi
rm -f "$tmp"

if [ "$fail" -eq 0 ]; then echo "SMOKE CHECK PASSED"; else echo "SMOKE CHECK FAILED"; fi
exit "$fail"
