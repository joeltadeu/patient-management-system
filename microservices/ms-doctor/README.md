![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-brightgreen)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://mit-license.org/)

## Doctor Microservice

## 📋 Overview

The Doctor Service API is responsible for managing the lifecycle of doctor profiles within the system. It provides endpoints to create, retrieve, update, and delete medical staff records, including essential details such as specialties, departments, and contact information.

---

## 🏗️ Architecture

![Alt text](../../__assets/images/doctor-architecture.png?raw=true "Architecture Diagram")


---

## ️🗄️ Database

![Alt text](../../__assets/images/database-doctor.png "Entity Relationship Diagram")

---

## 📚 API Endpoints

Every request needs a JWT (`Authorization: Bearer <token>`). Doctors read and update their own record, patients can read any doctor, and administrators can do everything.

### List All Doctors
- **Endpoint:** `GET /v1/doctors`
- **Description:** Retrieves the registered doctors, newest first. Administrators only. Filters: `firstName`, `lastName`, `email`, `speciality`; paging: `pageNumber`, `pageSize`.
- **Response:** `200 OK` with a page of doctors.

Response Example:
```json
{
  "content": [
    {
      "id": 6,
      "firstName": "Zachary",
      "lastName": "Cronin",
      "title": "Dr.",
      "speciality": "Primary Care",
      "email": "zachary.cronin@medicalclinic.com",
      "phone": "898-538-0178",
      "department": "Primary Care"
    },
    {
      "id": 5,
      "firstName": "Suzanne",
      "lastName": "Brekke",
      "title": "Dr.",
      "speciality": "Primary Care",
      "email": "suzanne.brekke@medicalclinic.com",
      "phone": "562-352-3911",
      "department": "Primary Care"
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
  "size": 10,
  "number": 0,
  "sort": {
    "empty": false,
    "sorted": true,
    "unsorted": false
  },
  "first": true,
  "numberOfElements": 2,
  "empty": false
}
```

### Retrieve Doctor by ID
- **Endpoint:** `GET /v1/doctors/{id}`
- **Description:** Fetches details of a specific doctor by their ID.
- **Response:** `200 OK` with a JSON object of the doctor.

Response Example:
```json
{
  "id": 6,
  "firstName": "Zachary",
  "lastName": "Cronin",
  "title": "Dr.",
  "speciality": "Primary Care",
  "email": "zachary.cronin@medicalclinic.com",
  "phone": "898-538-0178",
  "department": "Primary Care"
}
```

### Create New Doctor
- **Endpoint:** `POST /v1/doctors`
- **Description:** Registers a new doctor and creates the login account in ms-auth. Administrators only. The password needs at least 8 characters, with an upper case letter, a digit and one of `@$!%*?&`.
- **Response:** `201 Created` with a JSON object of the created doctor.
   
Request Example:
```json
{
  "firstName": "Zachary",
  "lastName": "Cronin",
  "title": "Dr.",
  "specialityId": 1,
  "email": "zachary.cronin@medicalclinic.com",
  "phone": "898-538-0178",
  "department": "Primary Care",
  "initialPassword": "Doctor@1234!"
}
```

Response Example:
```json
{
  "id": 6,
  "firstName": "Zachary",
  "lastName": "Cronin",
  "title": "Dr.",
  "speciality": "Primary Care",
  "email": "zachary.cronin@medicalclinic.com",
  "phone": "898-538-0178",
  "department": "Primary Care"
}
```

### Update Doctor Information
- **Endpoint:** `PUT /v1/doctors/{id}`
- **Description:** Updates the information of an existing doctor.
- **Response:** `200 OK` without a body.

Request Example:
```json
{
  "firstName": "Zachary",
  "lastName": "Cronin",
  "title": "Dr.",
  "specialityId": 2,
  "email": "zachary_cronin@medicalclinic.com",
  "phone": "654-723-5432",
  "department": "Primary Care"
}
```

### Delete Doctor
- **Endpoint:** `DELETE /v1/doctors/{id}`
- **Description:** Deletes the doctor and disables the login account. Administrators only.
- **Response:** `204 No Content` without a body.

---

## 📘 Documentation & Testing

### OpenAPI / Swagger
Once service is running, you can access the interactive API documentation:

http://localhost:9194/swagger-ui.html through the gateway, or http://localhost:8082/swagger-ui/index.html when it runs outside Docker.

![Alt text](../../__assets/images/doctor-openapi-documentation.png?raw=true "OpenAPI Documentation Example")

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
./mvnw -pl microservices/ms-doctor spring-boot:run -Dspring-boot.run.profiles=local
```

### Running as a Container

Microservice includes a **Dockerfile** to build a lightweight, secure container image using [Distroless](https://github.com/GoogleContainerTools/distroless).

```dockerfile
FROM gcr.io/distroless/java25-debian13:nonroot

COPY target/doctor-service.jar /app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Execute the command below to run the container individually (requires the database, Eureka and the Config Server to be running):

```bash
docker run -e SPRING_PROFILES_ACTIVE=docker -e JWT_SECRET=$JWT_SECRET -e DB_PASSWORD=$DOCTOR_DB_PASSWORD --network patient-management-system_default -p 8082:8082 pms/doctor-service
```
---

## 🛠️ Stack

- Java 25
- Spring Boot 4.2.1
- Spring Data JPA
- Spring Cloud OpenFeign
- OpenAPI 3.1.0
- MariaDB

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](https://mit-license.org/) file for details.

---