#!/usr/bin/env bash
# Checks the running system end to end. Start it first: docker compose up -d --build
set -euo pipefail
cd "$(dirname "$0")"
set -a; . ./.env; set +a
VISITS=http://localhost:8081 AUDIT=http://localhost:8082

fail() { echo "FAIL: $*" >&2; exit 1; }
ok() { echo "ok: $*"; }
wait_for() { for _ in $(seq 90); do curl -fs -o /dev/null "$1/actuator/health" && return; sleep 1; done; fail "$1 did not start"; }
as() { local user=$1; shift; local var="${user^^}_PASSWORD"; curl -s -u "$user:${!var}" -H 'Content-Type: application/json' "$@"; }
code() { as "$@" -o /dev/null -w '%{http_code}'; }
expect() { [ "$1" = "$2" ] || fail "$3: expected $2, got $1"; ok "$3"; }
audit_count() { as auditor "$AUDIT/api/audit?visitId=$1" | grep -o '"eventId"' | wc -l; }
wait_audit() { for _ in $(seq 40); do [ "$(audit_count "$1")" = "$2" ] && return; sleep 1; done; fail "visit $1: expected $2 audit entries, got $(audit_count "$1")"; }

wait_for $VISITS; wait_for $AUDIT
# A random future time, so the script can run again on the same data.
slot=$(date -u -d "+$((RANDOM % 3000 + 1)) days" +%Y-%m-%dT)$(printf '%02d:%02d:%02d' $((RANDOM % 24)) $((RANDOM % 60)) $((RANDOM % 60)))
new="{\"patientId\": 1, \"startsAt\": \"$slot\", \"reason\": \"Follow-up\"}"

expect "$(code viewer -X POST -d "$new" $VISITS/api/visits)" 403 "a viewer can't book"
expect "$(curl -s -o /dev/null -w '%{http_code}' $VISITS/fhir/Patient/1)" 401 "no login, no patient data"

tmp=$(mktemp -d)
pids=()
for i in $(seq 10); do code scheduler -X POST -d "$new" $VISITS/api/visits > "$tmp/$i" & pids+=($!); done
wait "${pids[@]}"
codes=$(for i in $(seq 10); do cat "$tmp/$i"; echo; done | sort | uniq -c | xargs)
expect "$codes" "1 201 9 409" "10 bookings at once: one wins"

id=$(as scheduler $VISITS/api/patients/1/visits | grep -o "{\"id\":[0-9]*,\"patientId\":1,\"startsAt\":\"$slot" | grep -o '[0-9]*' | head -1)
expect "$(code scheduler -X PATCH -d '{"status":"CANCELLED"}' $VISITS/api/visits/$id/status)" 200 "cancel the visit"
wait_audit "$id" 2; ok "both changes reached the audit service"
expect "$(code scheduler "$AUDIT/api/audit?visitId=$id")" 401 "only the auditor can read the audit log"

if docker compose exec -T audit-db psql -U clinic -d audit -c "update audit_entry set actor = 'x' where visit_id = $id" >/dev/null 2>&1; then
  fail "the audit log was edited"; fi
ok "the database refuses to edit the audit log"

if [ "${SKIP_RESTART:-}" != 1 ]; then
  docker compose stop audit-service >/dev/null 2>&1
  expect "$(code scheduler -X POST -d "$new" $VISITS/api/visits)" 201 "booking works while the audit service is down"
  id=$(as scheduler $VISITS/api/patients/1/visits | grep -o "{\"id\":[0-9]*,\"patientId\":1,\"startsAt\":\"$slot\",\"reason\":\"Follow-up\",\"status\":\"SCHEDULED\"" | grep -o '[0-9]*' | head -1)
  docker compose start audit-service >/dev/null 2>&1; wait_for $AUDIT
  wait_audit "$id" 1; ok "the audit service caught up after a restart"
fi
echo "All checks passed."
