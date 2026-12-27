#!/bin/bash
# Runs once, when the database is empty. It creates a schema for each service and a user that can
# read and write the rows of that schema only. Flyway creates the tables.
set -e

create() {
  mariadb -uroot -p"$MARIADB_ROOT_PASSWORD" <<SQL
CREATE DATABASE \`pms-$1\` CHARACTER SET utf8mb4;
CREATE USER 'pms-$1'@'%' IDENTIFIED BY '$2';
GRANT SELECT, INSERT, UPDATE, DELETE ON \`pms-$1\`.* TO 'pms-$1'@'%';
SQL
}

create auth "$AUTH_DB_PASSWORD"
create patient "$PATIENT_DB_PASSWORD"
create doctor "$DOCTOR_DB_PASSWORD"
create appointment "$APPOINTMENT_DB_PASSWORD"
