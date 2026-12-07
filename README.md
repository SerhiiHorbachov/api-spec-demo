# API-first microservices demo: gym-svc → analytics-svc

```
                    apispec-svc 1.0.0  (API catalogue: a jar with YAML only, no code, no port)
                    ├── openapi/common.yaml          Action, ErrorResponse, shared error responses
                    ├── openapi/gym-api.yaml         POST /trainings
                    └── openapi/analytics-api.yaml   POST /training-logs
                              │  mvn install → ~/.m2/repository/com/tokenkeepers/apispec-svc/1.0.0/
              ┌───────────────┴────────────────┐
              ▼                                ▼
   gym-svc :8081                         analytics-svc :8082
   server  ← gym-api.yaml        (spring-boot)          server ← analytics-api.yaml (spring-boot)
   client  ← analytics-api.yaml  (spring-http-interface)
              │                                ▲
              └──── POST /training-logs ───────┘
```

| | gym-svc | analytics-svc |
|---|---|---|
| Implements (controller `implements` generated interface) | `TrainingsApi` ← gym-api.yaml | `TrainingLogsApi` ← analytics-api.yaml |
| Calls (Spring implements the generated interface at runtime) | `TrainingLogsApi` ← analytics-api.yaml | – |
| Generator | `spring`, libraries `spring-boot` + `spring-http-interface` | `spring`, library `spring-boot` |
| Model names | `...Dto` (`modelNameSuffix=Dto`) | `...Dto` |

Requirements: JDK 21 and Docker (gym-svc stores trainings in Postgres). Maven does not need to be installed: each service
has a Maven Wrapper (`./mvnw`, `mvnw.cmd` on Windows) that downloads the pinned Maven 3.9.16 on first use.

## Business logic

* **gym-svc** `POST /trainings` looks up the training duration, stores the training in Postgres (`trainings` table)
  and forwards it to analytics-svc. Both happen in one transaction: if analytics-svc fails, nothing is stored.

  | trainingType | YOGA | BJJ | UPPER_BODY | LOWER_BODY | CORE |
  |---|---|---|---|---|---|
  | minutes | 60 | 90 | 45 | 50 | 30 |

* **analytics-svc** `POST /training-logs` adds or subtracts minutes per trainer per month (months in UTC).
  Removing more minutes than the trainer has returns 400.

* Status codes

  | | gym-svc | analytics-svc |
  |---|---|---|
  | 200 | training processed | updated monthly total |
  | 400 | invalid request, or analytics-svc rejected it | invalid request, or removing too many minutes |
  | 503 | analytics-svc returned 503, is down, or timed out | maintenance mode is on |
  | 500 | unexpected error | unexpected error |

All mandatory fields, `minLength` and `minimum` rules are declared in the YAML. The generated code
enforces them; there is no hand-written validation code.

## Run it

```bash
# 1. Publish the API catalogue to the local Maven repository
cd apispec-svc && ./mvnw clean install && cd ..
ls ~/.m2/repository/com/tokenkeepers/apispec-svc/1.0.0/

# 2. Terminal 1
cd analytics-svc && ./mvnw spring-boot:run

# 3. Terminal 2 (starts Postgres from gym-svc/compose.yaml automatically, Flyway creates the schema)
cd gym-svc && ./mvnw spring-boot:run

# Look at the stored trainings
cd gym-svc && docker compose exec postgres psql -U gym -c 'select * from trainings'
```

Look at `target/generated-sources/` in both services: nobody wrote that code.

## Demo script

```bash
# 200: add a YOGA training (60 min)
curl -s -X POST localhost:8081/trainings -H 'Content-Type: application/json' \
  -d '{"trainerId":"trainer-42","trainingType":"YOGA","action":"add","datetime":"2026-12-01T18:00:00Z"}'

# 200: add a BJJ training (90 min). Ask analytics directly to see the total
curl -s -X POST localhost:8081/trainings -H 'Content-Type: application/json' \
  -d '{"trainerId":"trainer-42","trainingType":"BJJ","action":"add","datetime":"2026-12-05T10:00:00Z"}'

# 400 from the contract: trainerId missing
curl -s -X POST localhost:8081/trainings -H 'Content-Type: application/json' \
  -d '{"trainingType":"YOGA","action":"add","datetime":"2026-12-01T18:00:00Z"}'

# 400 from the contract: unknown enum value
curl -s -X POST localhost:8081/trainings -H 'Content-Type: application/json' \
  -d '{"trainerId":"trainer-42","trainingType":"PILATES","action":"add","datetime":"2026-12-01T18:00:00Z"}'

# 400 passed through from analytics: removing more minutes than exist in January
curl -s -X POST localhost:8081/trainings -H 'Content-Type: application/json' \
  -d '{"trainerId":"trainer-42","trainingType":"BJJ","action":"remove","datetime":"2027-01-10T10:00:00Z"}'

# 503: stop analytics-svc (Ctrl+C) and repeat the first request
# 503 from analytics itself: restart it with maintenance mode
#   cd analytics-svc && ./mvnw spring-boot:run -Dspring-boot.run.arguments=--analytics.maintenance-mode=true
```

## Integration tests (gym-svc)

```bash
cd gym-svc && ./mvnw verify   # integration tests (*IT) run here, via Failsafe; needs Docker
```

`TrainingIT` starts the real gym-svc against two Testcontainers:

* **Postgres** (`@ServiceConnection`): the real Flyway migration runs, and the test counts the rows afterwards.
* **WireMock** in place of analytics-svc. Its stubs are plain JSON, one file per scenario, in
  `src/test/resources/wiremock/mappings/`. The test reads gym-svc's request and expected response from
  `src/test/resources/scenarios/<scenario>/`.

| trainerId | analytics (WireMock) returns | gym-svc returns | rows stored |
|---|---|---|---|
| `trainer-ok` | 200 | 200 | 1 |
| `trainer-rejected` | 400 | 400 `ANALYTICS_REJECTED` | 0 (rolled back) |
| `trainer-broken` | 500 | 500 `ANALYTICS_ERROR` | 0 (rolled back) |
| `trainer-unavailable` | 503 | 503 `ANALYTICS_UNAVAILABLE` | 0 (rolled back) |

Talking points:

* Each stub matches the **exact** body gym-svc must send (`equalToJson`). If gym-svc sends something else, no stub
  matches, WireMock answers 404, and the test fails. Try it: change YOGA to 61 minutes in `TrainingDurations`.
* The rollback is checked against a real Postgres, not an in-memory database that behaves differently.
* Spring Boot ignores `compose.yaml` during tests, so local-dev Postgres and Testcontainers do not clash.

## Versioning exercises

**Additive change (1.0.0 → 1.1.0).** Add an optional field `note` (string) to `CreateTrainingRequest`, bump
`<version>` in `apispec-svc/pom.xml`, `./mvnw clean install`. Move only gym-svc to `1.1.0`. analytics-svc stays on 1.0.0 and
nothing breaks.

**Adding an enum value, e.g. `PILATES` (MINOR?).** Release it, move gym-svc to the new version: it compiles, but a
PILATES request now returns 500 because `TrainingDurations` has no entry. Discuss: the contract allowed it, the
implementation was not ready. A new enum value in a *response* can also break old consumers.

**Breaking change (→ 2.0.0).** Rename `duration` to `durationMinutes` in `LogTrainingRequest`. Move analytics-svc to 2.0.0
and gym-svc stays on 1.0.0: every call now fails with 400 because `duration` is gone. Move gym-svc to 2.0.0: it no longer
compiles until the code is updated. A breaking change needs a major version and a migration plan, for example
`/v2/training-logs` running next to `/v1` until every consumer has moved.

## Talking points

* The specs are written and reviewed **before** any implementation.
* One catalogue, one version: changing any spec releases a new version of all of them.
  This is simple, but it creates version bumps for services that were not affected.
* Server side: **you implement** the generated interface. Client side: **Spring implements** it for you.
* gym-svc has two `ActionDto` and two `ErrorResponseDto` classes (server package and client package).
  We share the **contract**, not Java classes.
* Each service validates its own input and never trusts the caller, even when both use the same contract.
* In a real company, `mvn install` becomes `mvn deploy` to Nexus or Artifactory.
