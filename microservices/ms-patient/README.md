![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-brightgreen)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://mit-license.org/)

## Patient Microservice

## 📋 Overview

The Patient Service API manages comprehensive patient records, handling personal and demographic information. It provides endpoints to register new patients, retrieve individual profiles, update existing records, and manage patient data securely.

---

## 🏗️ Architecture

![Alt text](../../__assets/images/patient-architecture.png?raw=true "Architecture Diagram")


---

## ️🗄️ Database

![Alt text](../../__assets/images/database-patient.png "Entity Relationship Diagram")

---

## 📚 API Endpoints

Every request needs a JWT (`Authorization: Bearer <token>`). Patients read and update their own record, and administrators can do everything.

### List All Patients
- **Endpoint:** `GET /v1/patients`
- **Description:** Retrieves the registered patients, newest first. Administrators only. Filters: `firstName`, `lastName`, `email`; paging: `pageNumber`, `pageSize`.
- **Response:** `200 OK` with a page of patients.

Response Example:
```json
{
  "content": [
    {
      "id": 6,
      "firstName": "Abbie",
      "lastName": "Erdman",
      "email": "abbie.erdman@gmail.com",
      "address": "3456 Fox Street, California, 32121",
      "dateOfBirth": "1980-09-30"
    },
    {
      "id": 5,
      "firstName": "Hollis",
      "lastName": "Donnelly",
      "email": "hollis.donnelly@gmail.com",
      "address": "8369 Maple Road, New York, 10088",
      "dateOfBirth": "1978-10-14"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10,
    "sort": {
      "empty": false,
      "sorted": true,
      "unsorted": false
    },
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "last": true,
  "totalElements": 2,
  "totalPages": 1,
  "first": true,
  "size": 10,
  "number": 0,
  "sort": {
    "empty": false,
    "sorted": true,
    "unsorted": false
  },
  "numberOfElements": 2,
  "empty": false
}
```

### Retrieve Patient by ID
- **Endpoint:** `GET /v1/patients/{id}`
- **Description:** Fetches details of a specific patient by their ID.
- **Response:** `200 OK` with a JSON object of the patient.

Response Example:
```json
{
  "id": 6,
  "firstName": "Abbie",
  "lastName": "Erdman",
  "email": "abbie.erdman@gmail.com",
  "address": "2625 Main Street, Miami, 33177",
  "dateOfBirth": "1998-09-30"
}
```

### Create New Patient
- **Endpoint:** `POST /v1/patients`
- **Description:** Registers a new patient and asks ms-auth for a login account with a message, so the login exists a moment later. Administrators only. The password needs at least 8 characters, with an upper case letter, a digit and one of `@$!%*?&`.
- **Response:** `201 Created` with a JSON object of the created patient.
   
Request Example:
```json
{
  "firstName": "Abbie",
  "lastName": "Erdman",
  "email": "abbie.erdman@gmail.com",
  "dateOfBirth": "1998-09-30",
  "address": "2625 Main Street, Miami, 33177",
  "initialPassword": "Patient@1234!"
}
```

Response Example:
```json
{
  "id": 6,
  "firstName": "Abbie",
  "lastName": "Erdman",
  "email": "abbie.erdman@gmail.com",
  "address": "2625 Main Street, Miami, 33177",
  "dateOfBirth": "1998-09-30"
}
```

### Update Patient Information
- **Endpoint:** `PUT /v1/patients/{id}`
- **Description:** Updates the information of an existing patient.
- **Response:** `200 OK` without a body.

Request Example:
```json
{
  "firstName": "Abbie",
  "lastName": "Erdman",
  "email": "abbie_erdman@gmail.com",
  "address": "3456 Fox Street, California, 32121",
  "dateOfBirth": "1980-09-30"
}
```

### Delete Patient
- **Endpoint:** `DELETE /v1/patients/{id}`
- **Description:** Deletes the patient and disables the login account. Administrators only.
- **Response:** `204 No Content` without a body.

### Get the State of the Login
- **Endpoint:** `GET /v1/patients/{id}/login`
- **Description:** Says if the login account has the last change of the patient. `status` is `UP_TO_DATE`, `PENDING` or `FAILED`.
- **Response:** `200 OK` with a JSON object.

Response Example:
```json
{
  "status": "FAILED",
  "error": "Another login already uses the email 'someone@example.com'"
}
```

### Try the Login Again
- **Endpoint:** `POST /v1/patients/{id}/login/retry`
- **Description:** Sends a failed change of the login account again. Administrators only.
- **Response:** `202 Accepted` without a body, or `409 Conflict` when no change has failed.

---

## 📘 Documentation & Testing

### OpenAPI / Swagger
Once service is running, you can access the interactive API documentation:

http://localhost:9194/swagger-ui.html through the gateway, or http://localhost:8081/swagger-ui/index.html when it runs outside Docker.

![Alt text](../../__assets/images/patient-openapi-documentation.png?raw=true "OpenAPI Documentation Example")

### Postman Collection

A **Postman collection** is provided to test all APIs.
- Location: `../../__assets/postman-collection/PMS.postman_collection.json`

---

## 🔨 Build Project & Running Locally

To build the entire project, from the root of the repository:

```bash
./mvnw clean install
```

### Running Locally
From the root of the repository, with `JWT_SECRET` set and MariaDB on `localhost:3306`:

```bash
./mvnw -pl microservices/ms-patient spring-boot:run -Dspring-boot.run.profiles=local
```

### Running as a Container

Microservice includes a **Dockerfile** to build a lightweight, secure container image using [Distroless](https://github.com/GoogleContainerTools/distroless).

```dockerfile
FROM gcr.io/distroless/java25-debian13:nonroot

COPY target/patient-service.jar /app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Execute the command below to run the container individually (requires the database, RabbitMQ, Eureka and the Config Server to be running):

```bash
docker run -e SPRING_PROFILES_ACTIVE=docker -e JWT_SECRET=$JWT_SECRET -e DB_PASSWORD=$PATIENT_DB_PASSWORD -e RABBITMQ_PASSWORD=$RABBITMQ_PASSWORD --network patient-management-system_default -p 8081:8081 pms/patient-service
```
---

## 🛠️ Stack

- Java 25
- Spring Boot 4.2.1
- Spring Data JPA
- RabbitMQ (Spring AMQP)
- OpenAPI 3.1.0
- MariaDB

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](https://mit-license.org/) file for details.

---