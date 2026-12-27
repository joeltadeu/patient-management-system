# Blueprint: Java microservices

The rules for a new Java project. This repository is the example: each rule names the file to copy. Where this repository does not follow a rule yet, it is listed under [Where this repository differs](#where-this-repository-differs).

The front end has its [own blueprint](frontend.md), because a project may need only one of the two. The steps for one feature are in [CLAUDE.md](../../CLAUDE.md), which should be copied to the root of every new project.

## 1. Stack

| Part | Choice |
|---|---|
| Language | Java 25, the current long-term support version |
| Framework | Latest stable Spring Boot, and the Spring Cloud release made for it |
| Build | Maven with the wrapper. One parent POM holds every version |
| Database | MariaDB or MySQL. One schema per service |
| Migrations | Flyway |
| Data access | Spring Data JPA |
| Calls between services | OpenFeign with Resilience4j |
| Discovery, gateway, configuration | Eureka, Spring Cloud Gateway, Spring Cloud Config |
| Security | Spring Security, JWT |
| API documentation | OpenAPI, with springdoc |
| Logs, traces, metrics | Loki, Zipkin, Prometheus, all shown in Grafana |
| Tests | JUnit, Mockito, AssertJ, JaCoCo, Karate, Gatling |
| Packaging | Docker and Docker Compose |

Check for new versions before starting a project, and then at least once a quarter. Never use a snapshot or a milestone.

**When not to use all of it.** Eureka, a gateway and a config server pay off from about three services. A single application needs none of them. Keep the rest.

## 2. Folders

```
databases/       one Flyway module per schema
infra/           gateway, discovery, config server
libs/            code shared by the services: errors, security, DTOs
microservices/   one module per service
observability/   Prometheus and Grafana configuration
tests/           Karate and Gatling
frontend/        see the front-end blueprint
docs/, __assets/ documentation, diagrams (draw.io) and screenshots
CLAUDE.md  README.md  docker-compose.yml  .env.example  pom.xml
```

Inside a service, one package per layer. Example: [ms-doctor](../../microservices/ms-doctor/src/main/java/com/pms/doctor).

| Package | Job | May call |
|---|---|---|
| `controller` | HTTP, validation, OpenAPI, who owns the record | service |
| `service` | Business rules, transactions | repository, client |
| `repository` | Queries | database |
| `client` | Calls to other services | other services |
| `model` | JPA entities | |
| `config` | Beans and security | |

- A service never reads the schema of another service. It asks over HTTP.
- `libs` holds only what two or more services use. No business rules there.

## 3. Code

- SOLID, small classes, clear names, everything in English.
- Constructor injection with `final` fields. Lombok `@RequiredArgsConstructor` is fine.
- Constants or enums instead of repeated text and numbers.
- Early returns, `switch` expressions, maps or polymorphism instead of long `if`/`else` chains.
- Streams and lambdas when they are easier to read than the loop.
- Settings in a `@ConfigurationProperties` class. Example: `AppointmentProperties`.
- `@Transactional` on the service method. No HTTP call while a transaction is open.
- Never return `null` for "not found". Throw, or return an `Optional`.

## 4. API

- Paths are plural nouns with a version: `/v1/doctors/{id}`. A path that names an owner checks that owner.
- `POST` 201, `GET` and `PUT` 200, `DELETE` 204.
- Every list is paged, with a maximum page size.
- `@Valid` on every body and every filter. The limits match the columns of the table.
- One error format for all services, made in one place: [GlobalExceptionHandler](../../libs/lib-commons-pms/src/main/java/com/pms/exception/handler/GlobalExceptionHandler.java).

| Status | When |
|:---:|---|
| 400 | A value is missing or wrong. The answer names each field |
| 401 | No token, or one that is wrong or expired |
| 403 | A valid token without permission |
| 404 | The record does not exist |
| 409 | The state of the record does not allow it |
| 503 | A service this one needs is down |

A client mistake must never answer 500.

### OpenAPI

- Every endpoint has a summary, its parameters, every status it can answer and an example. Every DTO field has a `@Schema`.
- Swagger UI works on each service, and on one page through the gateway.
- Keep a Postman collection that logs in and stores the token.

## 5. Security

Check against the [OWASP Top 10](https://owasp.org/www-project-top-ten/).

| Risk | Rule |
|---|---|
| Broken access control | Three checks: valid token, role for the path (`SecurityConfig`), owner of the record (`@PreAuthorize`). Everything not listed needs a login |
| Injection | Spring Data methods, Criteria API or bound parameters. Never join text into SQL or JPQL. Sort only by a fixed list of columns |
| Secrets | From the environment. Start-up fails without them. `.env.example` has the names, `.env` is never committed |
| Passwords | BCrypt. The same answer for an unknown email and a wrong password. A limit on login attempts |
| Tokens | Short-lived, signed, checked by the gateway **and** by each service |
| Misconfiguration | Only `health`, `info` and `prometheus` are open. No stack trace in an answer. CORS lists the allowed addresses |
| Database access | One user per service, with rights on its own schema only. Never `root` |
| Containers | Small image, not running as `root`. Only the front end and the gateway are published |
| Components | Dependencies are scanned, and high findings are fixed before a release |
| Logs | Record failed logins and denied access. Never a password, a token or health data |

## 6. Infrastructure

**Gateway.** The only entrance. Each route is written down; nothing is exposed by accident. It checks the token and removes identity headers sent by the caller. Example: [RouterConfig](../../infra/infra-api-gateway/src/main/java/com/jmanagement/apigateway/config/RouterConfig.java).

**Eureka.** Services find each other by name. No fixed host names in the code.

**Config server.** Holds settings that change per environment or while running. Secrets do not go there.

**Resilience.** Every call to another service has a timeout, a retry, a circuit breaker and a fallback. Example: [ResilienceClient](../../microservices/ms-appointment/src/main/java/com/pms/appointment/client/ResilienceClient.java).

- Do not retry 4xx, and do not count 404 or 400 as failures of the circuit.
- Retry only what is safe to repeat.
- A read may answer with less data. A write must fail with 503 and save nothing.

**Docker Compose.** One command starts everything. Fixed image versions, health checks, and `depends_on` that waits for them.

## 7. Database

- Flyway is the only thing that creates or changes tables, in every environment.
- Never edit a migration that has run. Add a new one.
- `ddl-auto` is `validate` or `none`.
- `utf8mb4` for every table, so that every name can be stored.
- Primary key, foreign keys inside the schema, unique constraints, and an index for each column used to filter.
- Rules that two users can break at the same time, such as double bookings, need a constraint or a lock. A check in Java is not enough.
- Watch for N+1 queries when a list loads related records.

## 8. Observability

| What | Tool | Rule |
|---|---|---|
| Logs | Loki | Service, level and trace id on every line. The trace id is not a label |
| Traces | Zipkin | One trace through the gateway and all services. 100% locally, less in production |
| Metrics | Prometheus | `/actuator/prometheus` on every service, with percentiles for HTTP |
| Dashboards | Grafana | Stored as files and loaded at start-up |
| Alerts | Prometheus | A service is down, too many 5xx, slow answers, circuit open |
| Health | Actuator | Liveness and readiness |

Dashboards every project needs. Copy them from [observability/grafana](../../observability/grafana/provisioning/dashboards):

1. **Services**: up or down, requests, errors, response time, JVM memory, live logs.
2. **Logs, traces and metrics**: from a slow request to its trace and its log lines.
3. **Connection pools**: HikariCP active, waiting and timeouts.

## 9. Tests

| Kind | Tool | What it proves |
|---|---|---|
| Unit | JUnit, Mockito | Each rule and each error of the service |
| Repository | `@DataJpaTest`, H2 | Every query that was written by hand |
| API | MockMvc with the real security | Each status, each role, each wrong value |
| End to end | Karate | The main paths, through the gateway |
| Load | Gatling | Response time and errors with many users |

- **At least 80% line coverage per module.** JaCoCo fails the build below that. It is a floor, not the goal: cover the rules first.
- Test names say what should happen: `patientCannotReadAnotherPatient`.
- For each protected endpoint, test: no token, wrong role, someone else's record.
- Karate creates its own data, and can run twice in a row.
- Gatling has limits that make it fail, for example 95% of the answers under 800 ms and no failed request.
- `./mvnw verify` runs without Docker. Karate and Gatling need the running system.

## 10. Documentation

- **README**: overview, quick start that works on a clean machine, addresses and logins, architecture, database, API list with who may call it, how to run each kind of test, known limits.
- **Diagrams** in draw.io, with the source next to the PNG: architecture, one per database, and one per important flow.
- **Screenshots** of the real system.
- Javadoc on public classes, and where the reason is not obvious.

## 11. Before calling it finished

- [ ] A clean clone starts with the commands in the README
- [ ] `./mvnw verify` passes with 80% coverage in every module
- [ ] Karate passes twice in a row, and Gatling is inside its limits
- [ ] Every endpoint has its roles, its owner check and tests for 401 and 403
- [ ] No secret in git, and no known high vulnerability
- [ ] A request can be followed in Grafana from metric to trace to log
- [ ] The README, OpenAPI and diagrams match the code

## Where this repository differs

These rules are the goal. This is what the code did not do yet on 27 December 2026.

| Rule | Here today |
|---|---|
| Java 25 | Java 21, in the root POM, the images and the README |
| Flyway creates the tables | Docker Compose creates them with [pms-management.sql](../../databases/scripts/pms-management.sql). The Flyway modules exist but are not run, so each change must be made twice |
| `utf8mb4` | The doctor, patient and appointment tables are `latin1` |
| A database user per service | All services use `root` |
| Only the gateway is published | Every service and the database also publish their port |
| Containers do not run as `root` | The images do not set another user |
| Swagger on one page through the gateway | One page per service, on its own port |
| Maximum page size | None |
| Rules that two users can break need a lock | Two appointments can be made with one doctor at the same time, and appointments can be made in the past |
| Limit on login attempts | None |
| Alerts | None |
| Token refresh | The table exists, but nothing uses it. A session ends after 15 minutes |
