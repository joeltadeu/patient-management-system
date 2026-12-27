![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-brightgreen)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://mit-license.org/)

## Appointment Microservice

## 📋 Overview

The Appointment Service API handles the scheduling and tracking of medical consultations. It integrates with the Doctor and Patient services to validate participants, enabling the creation of appointments, retrieval of consultation details, and monitoring of appointment statuses.

---

## 🏗️ Architecture

![Alt text](../../__assets/images/appointment-architecture.png?raw=true "Architecture Diagram")


---

## ️🗄️ Database

![Alt text](../../__assets/images/database-appointment.png "Entity Relationship Diagram")

---

## 📚 API Endpoints

Every request needs a JWT (`Authorization: Bearer <token>`). Patients work with their own appointments only, and administrators can do everything.

| Method | Endpoint                                            | Description                                        |
|--------|-----------------------------------------------------|----------------------------------------------------|
| ![POST](https://img.shields.io/badge/POST-green) | `/v1/patients/{patientId}/appointments`             | Create an appointment                              |
| ![GET](https://img.shields.io/badge/GET-blue) | `/v1/patients/{patientId}/appointments`             | List the patient's appointments (paged)            |
| ![GET](https://img.shields.io/badge/GET-blue) | `/v1/patients/{patientId}/appointments/{id}`        | Get an appointment                                 |
| ![PUT](https://img.shields.io/badge/PUT-orange) | `/v1/patients/{patientId}/appointments/{id}`        | Update a scheduled appointment                     |
| ![POST](https://img.shields.io/badge/POST-green) | `/v1/patients/{patientId}/appointments/{id}/cancel` | Cancel a scheduled appointment                     |
| ![DELETE](https://img.shields.io/badge/DELETE-red) | `/v1/patients/{patientId}/appointments/{id}`        | Delete a scheduled appointment (administrators)    |
| ![GET](https://img.shields.io/badge/GET-blue) | `/v1/doctors/{doctorId}/appointments`               | List the doctor's appointments (that doctor)       |
| ![GET](https://img.shields.io/badge/GET-blue) | `/v1/appointments`                                  | List all appointments (administrators)             |

Changing an appointment that is no longer `SCHEDULED` returns `409 Conflict`, and so does a time when the doctor or the patient already has an appointment. A start in the past returns `400`. When the doctor or patient service is down, reads return only their ids and writes return `503`.

### Create New Appointment
- **Endpoint:** `POST /v1/patients/{patientId}/appointments`
- **Description:** Schedules a new appointment between a doctor and a patient.
- **Response:** `201 Created` with a JSON object of the created appointment.
   
Request Example:
```json
{
  "title": "Knee Pain Consultation",
  "type": "CONSULTATION",
  "startTime": "2030-10-21T14:30:00",
  "doctorId": 5,
  "description": "Patient is experiencing persistent knee pain after running. Initial consultation to diagnose the issue."
}
```

Response Example:
```json
{
  "id": 10,
  "patient": {
    "id": 6,
    "firstName": "Abbie",
    "lastName": "Erdman",
    "email": "abbie.erdman@gmail.com"
  },
  "doctor": {
    "id": 5,
    "firstName": "Suzanne",
    "lastName": "Brekke",
    "title": "Dr.",
    "speciality": "Primary Care"
  },
  "startTime": "2030-10-21T14:30:00",
  "endTime": "2030-10-21T15:30:00",
  "duration": 60,
  "description": "Patient is experiencing persistent knee pain after running. Initial consultation to diagnose the issue.",
  "type": "CONSULTATION",
  "status": "SCHEDULED"
}
```

---

## 📘 Documentation & Testing

### OpenAPI / Swagger
Once service is running, you can access the interactive API documentation:

http://localhost:9194/swagger-ui.html through the gateway, or http://localhost:8083/swagger-ui/index.html when it runs outside Docker.

![Alt text](../../__assets/images/appointment-openapi-documentation.png?raw=true "OpenAPI Documentation Example")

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
./mvnw -pl microservices/ms-appointment spring-boot:run -Dspring-boot.run.profiles=local
```

### Running as a Container

Microservice includes a **Dockerfile** to build a lightweight, secure container image using [Distroless](https://github.com/GoogleContainerTools/distroless).

```dockerfile
FROM gcr.io/distroless/java25-debian13:nonroot

COPY target/appointment-service.jar /app.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Execute the command below to run the container individually (requires the database, Eureka and the Config Server to be running):

```bash
docker run -e SPRING_PROFILES_ACTIVE=docker -e JWT_SECRET=$JWT_SECRET -e DB_PASSWORD=$APPOINTMENT_DB_PASSWORD --network patient-management-system_default -p 8083:8083 pms/appointment-service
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