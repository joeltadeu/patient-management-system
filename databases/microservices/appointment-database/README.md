# appointment-database

## Overview

Creates and seeds the `pms-appointment` schema used by [ms-appointment](../../../microservices/ms-appointment), which stores appointments. The [Flyway](https://documentation.red-gate.com/flyway) scripts are in `src/main/resources/db/migration`, and they run when this application starts.

Docker Compose does not need this project: it creates all four schemas from [databases/scripts/pms-management.sql](../../scripts/pms-management.sql). A change to one must be made in the other too.

## Entity Relationship Diagram (DER)

![Alt text](../../../__assets/images/appointment-der.png?raw=true "Appointment DER")

## Run the migrations

Create the schema first (``CREATE DATABASE `pms-appointment`;``). Then, from the root of the repository:

```bash
./mvnw -pl databases/microservices/appointment-database spring-boot:run -Dspring-boot.run.profiles=local
```

The `local` profile uses MariaDB on `localhost:3306`. For another server, set `database.url`, `database.username` and `database.password`.

Never edit a script that has already run: Flyway rejects it. Add a new one with a higher version.

## Stack

- Java 21
- Spring Boot 4.2.1
- Flyway
- MariaDB
