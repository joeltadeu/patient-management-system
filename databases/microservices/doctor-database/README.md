# doctor-database

## Overview

Creates and seeds the `pms-doctor` schema used by [ms-doctor](../../../microservices/ms-doctor), which stores doctors and specialities. The [Flyway](https://documentation.red-gate.com/flyway) scripts are in `src/main/resources/db/migration`, and they run when this application starts.

Docker Compose runs the same scripts with the Flyway image, in the container `pms-doctor-migrations`. This application is for a database outside Docker.

## Entity Relationship Diagram (DER)

![Alt text](../../../__assets/images/database-doctor.png "Doctor DER")

## Run the migrations

Create the schema first (``CREATE DATABASE `pms-doctor`;``). Then, from the root of the repository:

```bash
./mvnw -pl databases/microservices/doctor-database spring-boot:run -Dspring-boot.run.profiles=local
```

The `local` profile uses MariaDB on `localhost:3306`. For another server, set `database.url`, `database.username` and `database.password`.

Never edit a script that has already run: Flyway rejects it. Add a new one with a higher version.

## Stack

- Java 25
- Spring Boot 4.2.1
- Flyway
- MariaDB
