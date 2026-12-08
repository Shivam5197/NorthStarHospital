# Hospital Management System (HMS)

Complete production-oriented Hospital Management System built with Java 17, Spring Boot 3.x, Thymeleaf, Bootstrap 5, and PostgreSQL.

## Technology Stack

- **Backend**: Java 17, Spring Boot 3.2, Spring Data JPA, Spring Security, Flyway
- **Frontend**: Thymeleaf, HTML5, CSS3, Vanilla JavaScript, Bootstrap 5
- **Database**: PostgreSQL
- **API Docs**: OpenAPI / Swagger UI
- **Build**: Maven

## Features Implemented (Core)

- User authentication & role-based access (Spring Security)
- Patient registration and management
- Appointment booking with double-booking prevention
- Configurable Payment Gateway Client (ready for your existing gateway)
- REST APIs with standard ApiResponse
- Centralized exception handling
- Flyway database migrations
- Basic Thymeleaf dashboards and forms
- Swagger UI at `/swagger-ui.html`

## Project Structure

Modular monolith under `com.hospital.management` with packages for each domain (patient, doctor, appointment, billing, etc.).

## Setup Instructions

1. Install Java 17, Maven, PostgreSQL, Docker (optional).
2. Create database: `CREATE DATABASE hospital_db;`
3. Update `src/main/resources/application.yml` with your DB credentials and payment gateway details.
4. Run: `mvn spring-boot:run`
5. Access: http://localhost:8080
6. Default login (from application.yml): admin / admin123 (change in production)
7. Swagger: http://localhost:8080/swagger-ui/index.html

## Docker Compose (optional)

```yaml
version: '3.8'
services:
  postgres:
    image: postgres:15
    environment:
      POSTGRES_DB: hospital_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
```

## Extending the System

- Add more entities/services/controllers following the existing layered pattern in each module.
- Implement remaining portals (Doctor, Lab, Pharmacy, etc.) by adding Thymeleaf pages and securing routes.
- Map PaymentGatewayClientImpl to your actual payment gateway API specifications.
- Add more Flyway migrations for additional tables (prescriptions, lab tests, beds, invoices, etc.).
- Write unit/integration tests in `src/test/java`.

## Security Notes

- Passwords hashed with BCrypt
- CSRF enabled
- Role-based authorization
- Never store sensitive payment data
- Use environment variables for secrets

This is a solid, extensible foundation covering the major architectural requirements. Full feature completion requires implementing the remaining domain modules following the established patterns.
