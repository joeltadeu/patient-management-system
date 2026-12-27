![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-brightgreen)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2026.0.1-blue)
![React](https://img.shields.io/badge/React-19-149eca)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://mit-license.org/)

# Patient Management System (PMS)

A system to manage patients, doctors and appointments, built with Java 25, Spring Boot, MariaDB and React, on a microservices architecture.

![Appointments](__assets/images/screenshots/frontend-appointments.png)

## 📋 Overview

The goal of this project is to show, on one machine, everything a microservices system needs: the services, the infrastructure around them, the monitoring, the tests, and a front end to use it with. It is also the reference for new projects.

There are four microservices:

- **[ms-auth](microservices/ms-auth)**: Login, JWT tokens and user accounts.
- **[ms-doctor](microservices/ms-doctor)**: Doctors and their specialities.
- **[ms-patient](microservices/ms-patient)**: Patients and their personal details.
- **[ms-appointment](microservices/ms-appointment)**: Books, changes and cancels appointments. It asks the doctor and patient services whether both exist.

Key technical features:

- **Database**: Each service has its own [MariaDB](https://mariadb.com/docs/) schema and its own user. [Flyway](https://documentation.red-gate.com/flyway) creates the tables.
- **API gateway, discovery and configuration**: [Spring Cloud Gateway](https://spring.io/projects/spring-cloud-gateway), [Netflix Eureka](https://spring.io/projects/spring-cloud-netflix) and [Spring Cloud Config](https://spring.io/projects/spring-cloud-config).
- **Calls between services**: [OpenFeign](https://spring.io/projects/spring-cloud-openfeign), with retry and circuit breaker from [Resilience4j](https://resilience4j.readme.io/).
- **Security**: JWT, checked by the gateway and again by each service. A session is renewed without a new login, and too many wrong passwords have to wait.
- **Observability**: Logs in [Loki](https://grafana.com/docs/loki/latest/), traces in [Zipkin](https://zipkin.io/), metrics and alerts in [Prometheus](https://prometheus.io/), all shown in [Grafana](https://grafana.com/docs/grafana/latest/).

### Folders

| Folder | What is in it |
|---|---|
| [databases](databases) | The script that creates the schemas and their users, and Flyway migrations, one module per schema |
| [docs/blueprints](docs/blueprints) | The rules for new [Java](docs/blueprints/java.md) and [front-end](docs/blueprints/frontend.md) projects |
| [frontend](frontend) | React application and its browser tests |
| [infra](infra) | API gateway, discovery, config server |
| [libs](libs) | Code shared by the services: security, errors, DTOs |
| [microservices](microservices) | The four services |
| [observability](observability) | Prometheus and Grafana configuration |
| [tests](tests) | End-to-end tests (Karate) and load tests (Gatling) |
| [__assets](__assets) | Diagrams, screenshots and the Postman collection |
| [CLAUDE.md](CLAUDE.md) | The steps and rules for every new feature |

---

## 🚀 Quick Start

You need [Docker](https://docs.docker.com/get-docker/) and JDK 25 or newer (check with `java -version`). Maven comes with the project.

**1. Create the `.env` file**, with a secret that signs the login tokens, the passwords of the database users, and the address of the configuration repository. This replaces a `.env` you already have.

PowerShell:

```powershell
$names = 'JWT_SECRET', 'DB_ROOT_PASSWORD', 'AUTH_DB_PASSWORD', 'PATIENT_DB_PASSWORD', 'DOCTOR_DB_PASSWORD', 'APPOINTMENT_DB_PASSWORD'
$names | % { "$_=" + [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N') } | Out-File -Encoding ascii .env
"CONFIG_GIT_URI=https://github.com/joeltadeu/pms-config-repo.git" | Out-File -Encoding ascii -Append .env
```

Bash:

```bash
for name in JWT_SECRET DB_ROOT_PASSWORD AUTH_DB_PASSWORD PATIENT_DB_PASSWORD DOCTOR_DB_PASSWORD APPOINTMENT_DB_PASSWORD; do
  echo "$name=$(openssl rand -hex 32)"
done > .env
echo "CONFIG_GIT_URI=https://github.com/joeltadeu/pms-config-repo.git" >> .env
```

The database takes the passwords when it starts for the first time. To use other ones later, start again with an empty database: `docker compose down -v`.

**2. Build the jars.** This also runs the unit tests.

```bash
./mvnw -T 1C clean install
```

**3. Build the images and start everything.**

```bash
docker compose up -d --build
```

**4. Open http://localhost:4300.** Wait about a minute first, until the services have found each other in Eureka. Before that, some requests answer `503`.

| Account | Email | Password |
|---|---|---|
| Administrator | admin@pms.ie | Admin@1234! |
| Doctor | dr.smith@pms.ie | Doctor@1234! |
| Patient | john.doe@pms.ie | Patient@1234! |

### Everything that is running

| What | Address | Login |
|---|---|---|
| Front end | http://localhost:4300 | see above |
| API gateway | http://localhost:9194 | |
| Swagger UI, all services | http://localhost:9194/swagger-ui.html | |
| Eureka | http://localhost:8861 | |
| Grafana | http://localhost:3300 | admin / admin |
| Prometheus | http://localhost:9190 | |
| Zipkin | http://localhost:9511 | |

Eureka, Grafana, Prometheus and Zipkin answer only on this machine. The services, the config server, Loki and the database have no address outside Docker. Every container is called `pms-…`, and the ports are not the usual ones, so that this can run next to other projects.

These logins are for a local machine only. Do not put this setup on a server as it is.

### Useful commands

```bash
docker compose ps                        # what is running
docker compose logs -f appointment       # follow the log of one service
docker compose up -d --build doctor      # after changing and rebuilding one service
docker compose stop                      # stop, and keep the data
docker compose down                      # stop, and delete the containers. The data stays
docker compose down -v                   # the same, and delete the data
docker compose exec pms-mariadb sh -c 'mariadb -uroot -p"$MARIADB_ROOT_PASSWORD"'   # open the database
```

---

## 🏗️ Architecture

![Architecture](__assets/images/architecture.png)

Every diagram on this page can be edited with [draw.io](https://app.diagrams.net): open the files in [__assets/diagrams](__assets/diagrams), then export the PNG again to [__assets/images](__assets/images).

### Booking and cancelling an appointment

![Appointment flow](__assets/images/appointment-flow.png)

### Login and permissions

![Security flow](__assets/images/security-flow.png)

| Role | May |
|---|---|
| Administrator, `HEALTHCARE_ADMIN` | Everything |
| Doctor, `DOCTOR` | See and change their own details. See their own appointments, with the names of the patients |
| Patient, `PATIENT` | See and change their own details. Book, change and cancel their own appointments. See the names and specialities of the doctors |

### When a service is down

![Resilience](__assets/images/resilience.png)

The settings are in [application.yml](microservices/ms-appointment/src/main/resources/application.yml), and the code is in [ResilienceClient.java](microservices/ms-appointment/src/main/java/com/pms/appointment/client/ResilienceClient.java). `@Retry` is outside `@CircuitBreaker`, so every attempt counts, and only `@Retry` has the fallback. To see it, stop a service and book an appointment:

```bash
docker compose stop doctor
docker compose start doctor
```

---

## 🛠️ Technology Stack

- Language: Java 25, TypeScript
- Framework: Spring Boot 4.2, Spring Cloud 2026.0, React 19, Vite
- Data: MariaDB 12.3, Spring Data JPA, Flyway
- Resilience: Resilience4j
- Security: Spring Security, JWT (JSON Web Tokens)
- API Documentation: OpenAPI (Swagger)
- Logging: Logback, Loki
- Tracing: Zipkin (Micrometer Tracing)
- Monitoring: Prometheus, Grafana
- Tests: JUnit, Mockito, JaCoCo, Karate, Gatling, Vitest, Playwright
- Containerisation: Docker, Docker Compose

---

## 🌐 Infrastructure Services

### 🔀 API Gateway (`infra-api-gateway`)

The entrance to the system, on port 9194. It finds the services in Eureka. The routes are in [RouterConfig.java](infra/infra-api-gateway/src/main/java/com/jmanagement/apigateway/config/RouterConfig.java):

| Path | Service | Token |
|---|---|---|
| `/v1/auth/**` | auth-service | |
| `/v1/users`, `/v1/users/domain/{domainId}` | auth-service | checked |
| `/v1/doctors/*/appointments` | appointment-service | checked |
| `/v1/doctors/**`, `/v1/specialities` | doctor-service | checked |
| `/v1/patients`, `/v1/patients/{id}` | patient-service | checked |
| `/v1/patients/*/appointments/**`, `/v1/appointments/**` | appointment-service | checked |
| `/swagger-ui.html`, `/{auth,doctor,patient,appointment}/api-docs` | the gateway, that service | |
| `/config/**` | config-server | administrator |
| `/{auth,doctor,patient,appointment}/actuator/**` | that service | administrator |

A path that is not in this table answers `404`. The services use two such paths among themselves: the name of a patient, and the change of a login email.

### 🔍 Discovery (`infra-discovery-service`)

Eureka, on port 8861. Every service registers itself here.

![Eureka](__assets/images/screenshots/eureka.png)

### ⚙️ Config Server (`infra-config-server`)

Serves the files of the Git repository in `CONFIG_GIT_URI`. A service that cannot reach it starts with the values in its own `application.yml`.

**Example: the length of an appointment.** It is `pms.appointment.duration-minutes`, in `appointment-service/application.yml` of that repository. To change it without a restart, push the new value, and then, as an administrator:

```bash
curl -X POST http://localhost:9194/appointment/actuator/refresh -H "Authorization: Bearer $TOKEN"
```

---

## 🗄️ Database

[create-databases.sh](databases/scripts/create-databases.sh) creates the four schemas when the database starts for the first time, each with a user that can only read and write its own rows. Then [Flyway](databases/microservices) creates the tables: Docker Compose runs the migrations of each schema before its service starts. To change a table, add a migration.

The data is in the Docker volume `mariadb-data`, and stays when the containers are deleted.

**[pms-auth](databases/microservices/auth-database)**

![Authentication database](__assets/images/database-auth.png)

**[pms-doctor](databases/microservices/doctor-database)**

![Doctor database](__assets/images/database-doctor.png)

**[pms-patient](databases/microservices/patient-database)**

![Patient database](__assets/images/database-patient.png)

**[pms-appointment](databases/microservices/appointment-database)**

![Appointment database](__assets/images/database-appointment.png)

---

## 📚 API List

All paths go through the gateway, `http://localhost:9194`. Send the token as `Authorization: Bearer <token>`. An administrator may use all of them.

### 🔐 Authentication Service

| Method | Path | Description | Who |
|:---:|---|---|---|
| POST | `/v1/auth/login` | Log in, and get an access token and a refresh token | everyone |
| POST | `/v1/auth/refresh` | Get new tokens for a refresh token. Each works once | everyone |
| POST | `/v1/auth/logout` | End the session of a refresh token | everyone |
| POST | `/v1/users` | Create a login for a doctor or patient | administrators |
| DELETE | `/v1/users/domain/{domainId}?role=` | Disable a login | administrators |

### 🩺 Doctor Service

| Method | Path | Description | Who |
|:---:|---|---|---|
| GET | `/v1/doctors` | List doctors | administrators |
| GET | `/v1/doctors/names` | List names and specialities, sorted by name | patients |
| GET | `/v1/specialities` | List specialities | everyone with a token |
| GET | `/v1/doctors/{id}` | Show a doctor | that doctor, patients |
| POST | `/v1/doctors` | Create a doctor and the login | administrators |
| PUT | `/v1/doctors/{id}` | Change a doctor, and the email of the login | that doctor |
| DELETE | `/v1/doctors/{id}` | Delete a doctor | administrators |

### 🧑 Patient Service

| Method | Path | Description | Who |
|:---:|---|---|---|
| GET | `/v1/patients` | List patients | administrators |
| GET | `/v1/patients/{id}` | Show a patient | that patient |
| POST | `/v1/patients` | Create a patient and the login | administrators |
| PUT | `/v1/patients/{id}` | Change a patient, and the email of the login | that patient |
| DELETE | `/v1/patients/{id}` | Delete a patient | administrators |

### 📅 Appointment Service

| Method | Path | Description | Who |
|:---:|---|---|---|
| GET | `/v1/appointments` | List all appointments | administrators |
| GET | `/v1/doctors/{doctorId}/appointments` | List the appointments of a doctor | that doctor |
| GET | `/v1/patients/{patientId}/appointments` | List the appointments of a patient | that patient |
| GET | `/v1/patients/{patientId}/appointments/{id}` | Show an appointment | that patient |
| POST | `/v1/patients/{patientId}/appointments` | Book an appointment | that patient |
| PUT | `/v1/patients/{patientId}/appointments/{id}` | Change an appointment | that patient |
| POST | `/v1/patients/{patientId}/appointments/{id}/cancel` | Cancel an appointment | that patient |
| DELETE | `/v1/patients/{patientId}/appointments/{id}` | Delete an appointment | administrators |

Lists take `pageNumber`, starting at 0, and `pageSize`, at most 100. An appointment cannot start in the past, and a doctor has one appointment at a time.

### Example

```bash
TOKEN=$(curl -s http://localhost:9194/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"john.doe@pms.ie","password":"Patient@1234!"}' | sed 's/.*"accessToken":"\([^"]*\)".*/\1/')

curl http://localhost:9194/v1/patients/1/appointments -H "Authorization: Bearer $TOKEN"
```

### Error responses

| Status | When |
|:---:|---|
| 400 | A value is missing or wrong. `attributes` says which |
| 401 | No token, a token that has expired (after 15 minutes), or a wrong password |
| 403 | The account may not do this |
| 404 | The record does not exist |
| 409 | The appointment is not in the `SCHEDULED` state, or the doctor is busy at that time |
| 429 | Five wrong passwords for one email. Wait 15 minutes |
| 503 | A service that is needed is not running |

---

## 📘 Documentation & Testing

### OpenAPI / Swagger

One page has the API of every service: http://localhost:9194/swagger-ui.html. Choose the service at the top right. To try a protected endpoint, log in, press **Authorize** and paste the token.

![Swagger](__assets/images/screenshots/swagger.png)

### Postman Collection

Import [PMS.postman_collection.json](__assets/postman-collection/PMS.postman_collection.json) and one of the environments in the same folder: `PMS-gateway`, or `PMS-microservices` for services that you run outside Docker. Send a login request first. The collection keeps the token.

---

## 🖥️ Front end

React with TypeScript, in [frontend](frontend). nginx serves it on port 4300 and sends `/api` to the gateway. Every endpoint in the list above has a place in it.

**Login**

![Login](__assets/images/screenshots/frontend-login.png)

**Doctors**

![Doctors](__assets/images/screenshots/frontend-doctors.png)

**One doctor**

![Doctor](__assets/images/screenshots/frontend-doctor.png)

**Patients**

![Patients](__assets/images/screenshots/frontend-patients.png)

**Booking an appointment, as a patient**

![Booking](__assets/images/screenshots/frontend-booking.png)

**The appointments of a doctor**

![Appointments of a doctor](__assets/images/screenshots/frontend-doctor-appointments.png)

**Logins**

![Logins](__assets/images/screenshots/frontend-logins.png)

**On a phone**

<img src="__assets/images/screenshots/frontend-phone.png" alt="Appointments on a phone" width="300">

To work on it, with the rest of the system running and [Node.js](https://nodejs.org/) 24 or later:

```bash
cd frontend
npm install
npm run dev     # http://localhost:5173, reloads when you save
npm run lint
npm run build   # checks the types, and builds into dist
```

---

## 🔍 Centralized Logging

Every microservice writes to the console and, in Docker, sends the same lines to Loki. They are sent in groups, so a new line can take up to a minute to appear. Read them in Grafana, under **Explore**. Some searches:

```
{app="doctor-service", level="ERROR"}
{app=~".+"} | traceID="<id copied from Zipkin>"
```

![Logs, traces and metrics](__assets/images/screenshots/grafana-logs.png)

---

## 🕵️ Distributed Tracing

Zipkin shows one request through all services.

![Zipkin](__assets/images/screenshots/zipkin.png)

Every request is traced. For heavy traffic, lower `management.tracing.sampling.probability`.

---

## 📊 Monitoring

### Prometheus

Reads the metrics of every service, the gateway and Eureka every 5 seconds.

![Prometheus](__assets/images/screenshots/prometheus.png)

It also checks the rules in [alerts.yml](observability/prometheus/alerts.yml). http://localhost:9190/alerts shows which are active. They are not sent anywhere; that needs [Alertmanager](https://prometheus.io/docs/alerting/latest/alertmanager/).

| Alert | When |
|---|---|
| `ServiceDown` | A service does not answer for 1 minute |
| `ServerErrors` | More than 5% of the answers are server errors |
| `SlowAnswers` | 5% of the answers take more than a second, for 5 minutes |
| `CircuitOpen` | Calls to the doctor or patient service are stopped |

### Grafana

Three dashboards are loaded at the start: **Microservices Observability**, **Logs, Traces & Metrics** and **HikariCP Connection Pools**.

![Grafana](__assets/images/screenshots/grafana.png)

---

## 🧪 Tests

### 🧩 Unit tests

```bash
./mvnw verify
```

They run without Docker, with an in-memory H2 database and the real security rules. The build fails when a module has less than 80% line coverage. The report of a module is in `target/site/jacoco/index.html`.

### 🔗 End-to-end tests

24 [Karate](https://github.com/karatelabs/karate) scenarios call the running system through the gateway:

```bash
./mvnw -pl tests/e2e-tests test -De2e
```

Add `-DgatewayUrl=http://localhost:19194` when the gateway has another address. The report is in `tests/e2e-tests/target/karate-reports`.

![Karate](__assets/images/karate-results_1.png)

### 🖱️ Front-end tests

```bash
cd frontend
npm install
npm test            # unit tests
npm run coverage    # the same, and fails below 80%
npm run e2e         # in Chrome, against the running system
```

The browser tests use the application as an administrator, a patient and a doctor. Set `URL` to test another address than http://localhost:4300.

### ⚡ Load tests

[Gatling](https://docs.gatling.io/) sends requests from many users at once. It fails when a request fails, or when 5% of the answers take 800 ms or more.

```bash
./mvnw -f tests/performance-tests/pom.xml gatling:test -Dgatling.simulationClass=com.pms.performance.simulation.PmsLoadSimulation -Dusers=5 -DdurationMinutes=2
```

`patientUrl`, `doctorUrl`, `appointmentUrl` and `authUrl` change the addresses. All of them start as the gateway. The report is in `tests/performance-tests/target/gatling`.

![Gatling](__assets/images/gatling-results.png)

---

## 🔨 Running One Service Outside Docker

The `local` profile expects MariaDB on port 3306, with the tables already made by the [Flyway module](databases/microservices) of the schema. It does not use Eureka: it calls the other services on `localhost`. Every service must use the same `JWT_SECRET`.

```bash
export JWT_SECRET=$(grep '^JWT_SECRET=' .env | cut -d= -f2)
./mvnw -pl microservices/ms-doctor spring-boot:run -Dspring-boot.run.profiles=local
```

---

## ⚠️ Known Limits

- A doctor has one appointment at a time, but a patient can book two doctors for the same time.
- The email of a deleted doctor or patient stays reserved, so nobody can use it for a new login.
- The list to choose a doctor from shows the first 100 names.
- Alerts are shown in Prometheus only. Nobody gets a message.
- Where the project does not follow its own rules yet is listed in the [Java blueprint](docs/blueprints/java.md#where-this-repository-differs).

---

## 📄 License

This project is licensed under the [MIT License](https://mit-license.org/).
