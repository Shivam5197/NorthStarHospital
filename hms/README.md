# Northstar Hospital Management System

Multi-speciality hospital platform for Northstar Hospital, Sonipat. One Spring Boot application serves the browser portals and the REST API. Reception, doctors, patients, laboratory, radiology, pharmacy, nursing, finance, stores, and a super admin each see only the work they are allowed to do.

Pages are server-rendered HTML (Thymeleaf) with Bootstrap-free custom CSS, vanilla JavaScript, and the hospital's own forms. Thymeleaf is used instead of JSP because an executable Spring Boot jar cannot reliably compile JSP, and the screens still call the same Java controllers and persist in the database.

## Stack

- Java 17, Spring Boot 3.2, Spring MVC, Spring Security, Spring Data JPA
- Maven
- Flyway migrations (`src/main/resources/db/migration`)
- PostgreSQL for a real deployment; the default profile uses an H2 file database in PostgreSQL mode so the app runs without installing a database
- OpenAPI / Swagger UI
- OpenPDF for prescriptions, invoices, laboratory reports, imaging reports, and discharge summaries
- JUnit 5, Mockito, MockMvc, JaCoCo

## Run

```bash
mvn spring-boot:run
```

Open the site, sign in, and use Swagger at `/swagger-ui.html`.

Demo password for every seeded account: `Northstar#1`

| Username | Role |
| --- | --- |
| superadmin | Super admin (audit, lock accounts) |
| admin | Administrator |
| reception | Reception |
| dr.sharma, dr.mehta, dr.iyer | Doctors |
| patient.anita, patient.imran, patient.sneha | Patients |
| lab | Laboratory |
| pharmacy | Pharmacist |
| nurse | Nurse |
| accounts | Finance |
| radio | Radiologist |
| stores | Inventory |

Patients can also register themselves at `/register`. That path can only create a patient. It cannot grant a staff role.

## PostgreSQL

```bash
docker compose up --build
```

Or point the `postgres` profile at your own server:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/hospital_db
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=postgres
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Hibernate does not create tables. Flyway applies `V1__init_schema.sql`. Schema changes belong in a new migration, not in `ddl-auto`.

## What you can do

- Register a patient, search the register, and open a chart (allergies, history, visits, prescriptions).
- Add a doctor. Monday to Saturday, 09:00–17:00, 30-minute slots are created automatically.
- Book, check in, cancel, and complete appointments. A doctor cannot be double-booked; cancelling frees the slot.
- During a consultation, write a note, a prescription, a laboratory request, and an imaging request, then bill the consultation fee.
- Accept a lab request, file a result, and download the PDF.
- Report an X-ray, CT, MRI, or ultrasound. The modality fee is added to the bill.
- Receive pharmacy stock, dispense against a prescription (unexpired batches, earliest expiry first), and bill it.
- Admit a patient onto a free bed, transfer, and discharge. An occupied bed is refused. Bed days are charged on discharge.
- Record vitals, nursing notes, and medicines given.
- Open an emergency case with red / yellow / green triage.
- Schedule a surgery. The same theatre cannot take two cases within two hours.
- Raise a charge, pay it through the payment sandbox, refund it, and submit an insurance claim.
- Download CSV of the patient register and PDFs of clinical and billing documents.
- Read the audit log and lock or unlock accounts (super admin). Five bad passwords lock a user.

Patients only see their own chart, bills, and documents. Doctors only see patients they have actually treated.

## Payment gateway

Billing does not know the gateway's JSON. `PaymentGatewayClient` is the only contract. `GatewayPayloadMapper` and `WebClientPaymentGatewayClient` are the placeholders for the gateway you already run. When you have the real specification, change the mapper, the paths, and the headers. Do not change invoice code.

Configuration (`payment.gateway` in `application.yml`, secrets from the environment):

- `PAYMENT_GATEWAY_API_KEY`
- `PAYMENT_WEBHOOK_SECRET`
- base URL, timeouts, and relative paths

The app never stores card numbers. A payment is successful only after the server asks the gateway again. The browser's return page is not trusted. Webhooks must carry an HMAC of `reference|status` and are safe to deliver twice. A second Pay click while a payment is still pending reuses the same gateway reference.

Until the real gateway is connected, a sandbox at `/sim-gateway` completes or declines a checkout. It is not a payment gateway product. It exists so the hospital workflows can be tried end to end.

## Tests

```bash
mvn test
```

Coverage is written to `target/site/jacoco/index.html`. Tests use an in-memory database and a mocked gateway. They do not call a live payment service.

## Layout

`com.hospital.management` is a modular monolith: patient, doctor, appointment, medicalrecord, prescription, laboratory, radiology, pharmacy, admission, bed, nursing, operationtheatre, emergency, billing, payment, insurance, inventory, notification, reports, and `integration.paymentgateway`. Controllers stay thin. REST responses use `ApiResponse` and do not return JPA entities.
