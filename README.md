# EduEvent Backend

A university team project for managing events, schedules, registrations, tickets and attendance. This repository contains the Spring Boot backend. The reporting module shows how organizers and administrators can measure participation across events.

**Java 25 · Spring Boot 4.1.2 · Spring Data JPA · PostgreSQL 18 · Flyway · JUnit · Mockito**

## My contribution — Module 8 reporting

I implemented the reporting and export endpoints, the JPQL queries behind the three metrics, role-based access checks and six service tests.

| Metric | What the query counts |
| --- | --- |
| `eventCount` | Distinct events with at least one session starting in the selected period |
| `registrationCount` | Distinct registrations for those sessions |
| `visitCount` | Distinct ticket checks marked `VALID` for those sessions |

The date filter applies to the **session start time**. For example, a registration made in October for a November session contributes to the November report. Both dates are inclusive. The service uses midnight after the last day as the exclusive upper bound.

### Run the reporting tests first

Use **JDK 25** with `JAVA_HOME` set. From the repository root in PowerShell, run

```powershell
.\mvnw.cmd "-Dtest=ReportingServiceImplTest" test
```

On Linux or macOS, use `sh ./mvnw -Dtest=ReportingServiceImplTest test`. The wrapper downloads Maven and dependencies on first use. These six tests mock the repository and current user, so they run independently of Docker, ticket keys and a live identity provider.

[Controller](src/main/java/pl/lodz/p/io/backend/site_administration/rest/ReportingController.java) · [Service](src/main/java/pl/lodz/p/io/backend/site_administration/service/impl/ReportingServiceImpl.java) · [JPQL queries](src/main/java/pl/lodz/p/io/backend/site_administration/repository/ReportingRepository.java) · [Tests](src/test/java/pl/lodz/p/io/backend/site_administration/service/impl/ReportingServiceImplTest.java)

## Reporting API

| Method and path | Result |
| --- | --- |
| `GET /api/v1/reporting` | JSON object with all three counts |
| `GET /api/v1/reporting/export` | Downloadable `report.csv` by default, or `report.json` with `format=JSON` |

Both endpoints require `from` and `to` in `YYYY-MM-DD` format. The optional `tagId` is a UUID. The service restricts organizers to their own events and permits administrators to query all events. An authenticated user with neither role receives **403 Forbidden**.

> **Snapshot limitation**
> The [current user provider](src/main/java/pl/lodz/p/io/backend/identity_provider/service/impl/SecurityContextCurrentUserProviderImpl.java) returns an unauthenticated user. The example request below therefore returns **401 Unauthorized** in this snapshot. The service tests demonstrate both authorized roles and the export formats.

```sh
curl -i "http://localhost:8080/api/v1/reporting?from=2026-11-01&to=2026-11-30"
```

The JSON export test uses the following fixture.

```json
{
  "eventCount": 4,
  "registrationCount": 12,
  "visitCount": 9
}
```

## Run the full backend

Install Docker with Compose, start the Docker engine and make OpenSSL with Ed25519 support available on your PATH. Reserve ports `8080` for the API and `5263` for PostgreSQL. Run all commands from the repository root.

### 1. Generate local ticket keys

The repository excludes private keys. Run this once in PowerShell on a fresh checkout. The application and integration tests use separate key pairs.

```powershell
openssl genpkey -algorithm ED25519 -out src/main/resources/ticket-jwt-private.pem
openssl pkey -in src/main/resources/ticket-jwt-private.pem -pubout -out src/main/resources/ticket-jwt-public.pem
openssl genpkey -algorithm ED25519 -out src/test/resources/ticket-jwt-test-private.pem
openssl pkey -in src/test/resources/ticket-jwt-test-private.pem -pubout -out src/test/resources/ticket-jwt-test-public.pem
```

### 2. Start the API

```powershell
$env:MAIL_USERNAME = 'local'
$env:MAIL_PASSWORD = 'local'
.\mvnw.cmd spring-boot:run
```

Spring Boot uses [Compose](compose.yaml) to start PostgreSQL. Flyway applies the [database migrations](src/main/resources/db/migration). The [development configuration](src/main/resources/application.yaml) uses a placeholder SMTP host and disables real Firebase delivery. The local values above do not enable outgoing email.

### 3. Run the full test suite

```powershell
.\mvnw.cmd test
```

Integration tests use Testcontainers and require Docker. REST integration tests share [BaseIntegrationTests](src/test/java/pl/lodz/p/io/backend/BaseIntegrationTests.java).

## Project structure

The [backend package](src/main/java/pl/lodz/p/io/backend) groups code by feature.

| Package | Responsibility |
| --- | --- |
| `event` | Management, filtering, scheduling, registration, tickets and attendance |
| `identity_provider` | User identity and security context |
| `site_administration` | Site administration and reporting |
| `notification` | Email and push notification services |
| `common` | Shared configuration and application infrastructure |

Each module exposes services and REST controllers. Keep repositories internal to their module and use services for cross-module calls. Tests mirror the main package structure.

The original team used module branches, integrated changes into `develop` and built deployment images from `main`. This portfolio repository contains a snapshot of that work.
