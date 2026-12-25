![Java](https://img.shields.io/badge/Java-21-orange)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://mit-license.org/)

# PMS Integration Test

## 📋 Overview

The PMS Integration Tests project provides a complete automated test suite for validating the core services of the
Patient Management System (PMS).
It uses the Karate Framework, a powerful BDD‑style testing tool designed for API automation, data-driven testing, and
parallel execution.
The goal of this project is to ensure that the Patient, Doctor, and Appointment microservices behave correctly across
their full CRUD lifecycle.
These tests run against real service endpoints and validate:

- Resource creation
- Retrieval by ID
- Listing endpoints
- Updates
- Deletions

---

## 🎯 Key Concepts

### Karate Framework

Karate is a test automation framework that combines API testing, data-driven testing, and assertions into a single DSL.

Key features used in this project:

- Feature files written in Gherkin
- Reusable scenarios via call and tags
- Dynamic data generation
- Parallel execution
- Automatic HTML reporting
- Environment-based configuration via karate-config.js

### Service Coverage

This suite validates three PMS microservices:

- Patient Service
- Doctor Service
- Appointment Service

Each service has its own feature file and Java test runner.

### Dynamic Test Data

The project uses Datafaker (via RandomData.java) to generate:

- Random first names
- Random last names
- Random emails

This ensures test isolation and avoids collisions.

---

## 📁 Project Structure

````arduino
e2e-tests/
│
├── pom.xml
├── src/test/java/com/pms/integration/
│   ├── AppointmentServiceTest.java
│   ├── DoctorServiceTest.java
│   ├── PatientServiceTest.java
│   ├── TestRunner.java
│   ├── util/RandomData.java
│   └── features/
│       ├── _config.json
│       ├── Auth.feature
│       ├── Appointment.feature
│       ├── AppointmentSteps.feature
│       ├── Doctor.feature
│       ├── DoctorSteps.feature
│       ├── Patient.feature
│       ├── PatientSteps.feature
│       └── data/
│           ├── appointment_request.json
│           ├── doctor_request.json
│           └── patient_request.json
│
└── src/test/resources/
    ├── karate-config.js
    └── logback-test.xml
````

## ▶️ Main Components

`TestRunner.java`

Runs all feature files in parallel using 5 threads.

Generates:

- Karate HTML report
- Cucumber JSON
- JUnit XML

`PatientServiceTest.java`

Executes only the Patient.feature scenarios tagged with @PatientService.

`DoctorServiceTest.java`

Executes only the Doctor.feature scenarios tagged with @DoctorService.

`AppointmentServiceTest.java`

Executes only the Appointment.feature scenarios tagged with @AppointmentService.

`RandomData.java`

Utility class using Datafaker to generate:

- Random first names
- Random last names
- Random emails

Used by feature files to avoid hardcoded test data.

---

## 🏗️ Architecture Diagram

![Alt text](../../__assets/images/karate-architecture.png?raw=true "Architecture Diagram")

---

## ⚙️ Configuration

`karate-config.js`

Configures:

- Environment selection (`local`, `k8s`, `swarm`)
- Base URLs for each service
- Global timeouts
- Loading `_config.json` with URI paths and default parameters

`logback-test.xml`

Configures logging for:

- Console output
- File logging (target/karate.log)
- Karate framework logs
- PMS integration logs

--- 

## 📦 Dependencies

````xml
<dependency>
    <groupId>io.karatelabs</groupId>
    <artifactId>karate-junit6</artifactId>
    <version>${karate.version}</version>
    <scope>test</scope>
</dependency>
````

Karate version: 2.1.5

---

## 💻 Running the Tests

The tests need the whole system running, so a normal build skips them and `-De2e` turns them on. Wait about a minute after start-up for every service to appear in Eureka.

To execute all tests, run from the root of the repository:

````bash
./mvnw -pl tests/e2e-tests -De2e test
````

Run only Patient tests:

````bash
./mvnw -pl tests/e2e-tests -De2e -Dtest=PatientServiceTest test
````

Run only Doctor tests:

````bash
./mvnw -pl tests/e2e-tests -De2e -Dtest=DoctorServiceTest test
````

Run only Appointment tests:

````bash
./mvnw -pl tests/e2e-tests -De2e -Dtest=AppointmentServiceTest test
````

Run with a specific environment:

````bash
./mvnw -pl tests/e2e-tests -De2e test -Dkarate.env=local
./mvnw -pl tests/e2e-tests -De2e test -Dkarate.env=k8s
./mvnw -pl tests/e2e-tests -De2e test -Dkarate.env=swarm
````

---

## 📊 Viewing Reports

After the test run completes, Karate automatically produces a full HTML report under the `target/karate-reports`
directory.
You can open the `karate-summary.html` file in any web browser to review the executed scenarios, request/response logs,
assertion results, and overall test statistics.

![Alt text](../../__assets/images/karate-results.png?raw=true "Karate Test Results Example")

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](https://mit-license.org/) file for details.

---