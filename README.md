# Clinical Visit Tracker

Schedules clinical visits and keeps a record of who changed what. Two Java services with their own databases talk through a message queue, and a small Salesforce screen shows the visits.

This is a learning project. All patient data is made up. It follows some ideas from healthcare rules (audit trail, access by role) but is **not** HIPAA or 21 CFR Part 11 compliant, so don't put real patient data in it.

```
 Salesforce screen (LWC + Apex)
        |  HTTPS
        v
 visit-service ---> visits database (visits + outbox)
        |  RabbitMQ
        v
 audit-service ---> audit database (append-only)
```

## Run it
You need Docker. A GitHub Codespace on this repository has it.
```
cp .env.example .env        # then choose your own passwords
docker compose up -d --build
./smoke-test.sh             # checks the running system
```
```
curl -u scheduler:<SCHEDULER_PASSWORD> localhost:8081/fhir/Patient/1
curl -u auditor:<AUDITOR_PASSWORD> "localhost:8082/api/audit?visitId=1"
```

| Request | Who | What it does |
|---|---|---|
| `POST /api/visits` | scheduler | Books a visit |
| `PATCH /api/visits/{id}/status` | scheduler | Completes or cancels it |
| `GET /api/patients/{id}/visits` | scheduler, viewer | Lists a patient's visits |
| `GET /fhir/Patient/{id}` | scheduler, viewer | Returns the patient as FHIR R4 JSON |
| `GET /api/audit?visitId=` (port 8082) | auditor | Shows who changed the visit and when |

## Design choices
- **Double booking:** a unique constraint in the database decides, so two requests at the same moment can't both win.
- **No lost events (transactional outbox):** a visit and its event are saved in one transaction. A background job sends the event and marks it only after RabbitMQ confirms it.
- **Repeats are harmless:** an event can arrive twice, and the audit service skips an ID it already has.
- **Bad messages:** after 5 failed tries, a message moves to the `audit.visits.dlq` queue.
- **Append-only log:** the app has no edit or delete, and a PostgreSQL trigger rejects changes.
- **Privacy:** events hold patient numbers, never names.

## Limits
- Demo users with basic login. Use HTTPS and a real login system outside your own machine.
- Run one copy of visit-service. With more, some events would be sent twice, which is safe but wasteful.
- Published outbox rows are never cleaned up.
- Reading a patient record is not logged, only changes to visits.

## Tests
`./mvnw test` in each service, `npm ci && npm test` in `salesforce`, and `./smoke-test.sh` for the whole system. GitHub Actions runs all of them.

## Salesforce screen
See [salesforce/README.md](salesforce/README.md).
