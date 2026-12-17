# Reto backend Pichincha

Two independent Java 21 / Spring Boot 3.5 reactive APIs for currency exchange. Experience validates the customer via GoREST and orchestrates support; support owns H2 through R2DBC and persists conversion audit. See [architecture](docs/architecture.md), [ADR](docs/adr/0001-design-decisions.md) and [test matrix](docs/test-matrix.md).

## Prerequisites

- JDK 21 and Maven 3.9.x (prefer 3.9.12 or later).
- Network access for Maven dependencies; GoREST access only for manual live demonstrations.
- NVD_API_KEY supplied by the operator for security/release.
- No Docker, external database or cloud deployment is required.

## Build and run

From repository root, package both independent executable JARs:

```bash
mvn -B package
```

Supply these variables to each process using a secure local mechanism (the commands below generate temporary demonstration keys in the current shell). Never commit actual values.

```bash
export APP_JWT_SECRET="$(openssl rand -base64 32)"
export APP_SUPPORT_JWT_SECRET="$(openssl rand -base64 32)"
export APP_LOGIN_USERNAME=demo
read -r -s -p 'Demo password (12-72 bytes): ' APP_LOGIN_PASSWORD
printf '\n'
export APP_LOGIN_PASSWORD
```

Run support on port 8082 and experience on port 8081, using the same **support signing key** in both processes. The public key and login configuration are only needed by experience. If using different terminals, supply the same generated values through your secure environment mechanism; do not regenerate the shared support key.

```bash
java -jar support-api/target/support-api-1.0.0-SNAPSHOT-exec.jar
```

```bash
java -jar experience-api/target/experience-api-1.0.0-SNAPSHOT-exec.jar
```

Default H2 is a local file (`pichincha-db.mv.db`); `APP_DB_URL` can select a different R2DBC H2 destination. Both APIs bind to loopback by default. Do not expose this demonstration configuration publicly.

Swagger:
- Experience: http://127.0.0.1:8081/swagger-ui.html
- Support: http://127.0.0.1:8082/swagger-ui.html

Import [Postman collection](postman/Pichincha.postman_collection.json). Set the collection username, password and a currently valid GoREST user ID locally; run login, create a directed rate, convert, query history, and update the rate. No passwords or JWTs are stored in the versioned collection.

## REST contracts

| Method | Experience path | Support path |
|---|---|---|
| POST | /auth/token | Not applicable |
| POST | /api/v1/exchange-rates | /internal/v1/exchange-rates |
| GET | /api/v1/exchange-rates/{source}/{target} | /internal/v1/exchange-rates/{source}/{target} |
| PUT | /api/v1/exchange-rates/{source}/{target} | /internal/v1/exchange-rates/{source}/{target} |
| POST | /api/v1/conversions | /internal/v1/conversions |
| GET | /api/v1/conversions/{id} | /internal/v1/conversions/{id} |

Public conversion request:

```json
{"userId":1,"amount":100,"sourceCurrency":"USD","targetCurrency":"PEN"}
```

Illustrative successful response (assuming the rate and a valid user exist):

```json
{
  "id":"9a47f0b5-2fae-4af9-a9d8-59b67a168d03",
  "userId":1,
  "userName":"Verified user",
  "requestedBy":"demo",
  "amount":100,
  "convertedAmount":375.00,
  "sourceCurrency":"USD",
  "targetCurrency":"PEN",
  "exchangeRate":3.75,
  "createdAt":"2026-01-01T00:00:00Z",
  "code":"CONVERSION_SUCCESS",
  "message":"Conversión realizada correctamente."
}
```

Functional error: `{"code":"RATE_NOT_FOUND","message":"No existe un tipo de cambio para las monedas solicitadas."}` (404). HTTP 400 validation, 401 authentication, 404 missing resource, 409 duplicate, 502 invalid/unavailable downstream and 504 downstream timeout. Security filters return standard 401/403 responses rather than application exception envelopes.

## Official quality gates

Run from repository root using Java 21:

```bash
./scripts/run_backend_tests.sh quality
./scripts/run_backend_tests.sh karate
./scripts/run_backend_tests.sh security
./scripts/run_backend_tests.sh load
./scripts/run_backend_tests.sh release
```

| Gate | Scope | Passing condition |
|---|---|---|
| quality | JUnit, integration, ArchUnit, Checkstyle, PMD, CPD, SpotBugs + FindSecBugs, JaCoCo | All tests and checks pass; instructions ≥74%, branches ≥52%, lines ≥75% per applicable bundle |
| karate | Real experience and support applications, real JWT, R2DBC H2, deterministic HTTP GoREST double | All discovered scenarios pass, nonempty discovery |
| security | OWASP Dependency-Check with NVD data | No unsuppressed finding with CVSS ≥7; no unused suppression |
| load | Gatling local end-to-end conversion and history | Failure percentage ≤1%, p95 ≤1500ms and positive successful request count |
| release | Quality, coverage, Karate and security, one Maven reactor cycle | All constituent checks pass |

The `load` profile is intentionally independent from Karate to avoid their test-library classpath interaction. Both `release` and `load` must pass before interview delivery. Load defaults: open workload ramps to 20 users/s in 10s, sustains for 30s; each user creates and retrieves a conversion. It measures the local controlled flow, not GoREST's production capacity. No assertion is reported as passing until actually executed.

Quality configurations originate from `pukllay-core` commit `9dd56fa6e292fa491f5a4bdc127ec2dc70ba3965`. Thresholds, rule sets and plugin versions are preserved; domain-specific exemptions and irrelevant OWASP suppressions are excluded. Checkstyle additionally enforces Javadoc presence.

Reports: module `target/surefire-reports`, `target/site/jacoco`, `target/checkstyle-result.xml`, `target/pmd.xml`, `target/spotbugsXml.xml`, `target/dependency-check`; Karate in `acceptance-tests/target/karate-reports`; Gatling in `acceptance-tests/target/gatling`.

## Certification status

Code, configurations and tests are supplied. Maven execution and measured coverage, SCA findings and performance results are not certified in the authoring environment. Run the gates and retain their real reports before submission.

## Demonstration scope

Login is a single externally configured demo account; the authenticated requester and externally validated beneficiary are deliberately distinct. For production, replace demo login with a governed identity provider, role-based rate administration, TLS, service identity, network policy, secrets manager, idempotency, monitoring and a resilient production database. These are not claimed as requirements implemented by this challenge.
