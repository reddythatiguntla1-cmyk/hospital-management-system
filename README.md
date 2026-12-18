# MediCare Hospital Management System

Spring Boot 3.4 (Java 17) + PostgreSQL + Bootstrap dashboard.

## Features
Dashboard statistics, and full CRUD with search/filtering for patients, doctors (specialization, availability
window), departments, appointments (booking, cancel, complete, double-booking and availability checks),
medical records and billing (mark as paid). Validation errors are returned as JSON and shown on the form fields.

## Architecture
`controller` (REST) -> `service` (business rules, transactions) -> `repository` (Spring Data JPA, Specifications
with bound parameters - no string-built SQL) -> `entity`. Request/response `dto` records are validated with
Bean Validation; `exception.GlobalExceptionHandler` maps errors to a consistent `ApiError` JSON.
The UI lives in `src/main/resources/static` (plain HTML/JS + Bootstrap from a CDN).

## REST API
| Resource | Endpoints |
|---|---|
| `/api/patients` | GET `?q=&gender=`, GET/PUT/DELETE `/{id}`, POST |
| `/api/doctors` | GET `?q=&specialization=&departmentId=&available=`, GET/PUT/DELETE `/{id}`, POST |
| `/api/departments` | GET `?q=`, GET/PUT/DELETE `/{id}`, POST |
| `/api/appointments` | GET `?q=&status=&doctorId=&patientId=&date=`, POST, GET/PUT/DELETE `/{id}`, PATCH `/{id}/cancel` |
| `/api/medical-records` | GET `?q=&patientId=&doctorId=`, GET/PUT/DELETE `/{id}`, POST |
| `/api/bills` | GET `?q=&status=&patientId=`, GET/PUT/DELETE `/{id}`, POST, PATCH `/{id}/pay` |
| `/api/dashboard` | GET statistics |
| `/actuator/health` | health check (liveness/readiness) |

## Configuration (environment variables)
The database connection is configured with **one** of the following (first match wins):

| Option | Variables |
|---|---|
| 1. JDBC URL | `DB_URL=jdbc:postgresql://<host>:<port>/<db>` |
| 2. Connection string | `DATABASE_URL=postgres://<user>:<password>@<host>:<port>/<db>` (`postgresql://` and `jdbc:` forms also accepted; URL-encoded credentials are decoded; port defaults to 5432) |
| 3. Separate variables | `DB_HOST`, `DB_PORT` (default 5432), `DB_NAME` |

| Variable | Purpose | Default |
|---|---|---|
| `DB_USERNAME` / `DB_PASSWORD` | DB credentials (override any credentials inside `DATABASE_URL`) | none; required unless in `DATABASE_URL` |
| `DB_SSLMODE` | Appends `sslmode=<value>` to the JDBC URL (e.g. `require`) | unset |
| `PORT` | HTTP port the app listens on | `8080` |
| `DDL_AUTO` | Hibernate schema mode | `update` (only adds missing tables/columns; never drops data) |

There is no localhost fallback: if no database variables are set the app fails fast at startup.
No credentials are stored in the repository. The mapping is done in
`config/DatabaseEnvironmentPostProcessor.java`.

## Prerequisites
* JDK 17 (`java -version` should report 17; `JAVA_HOME` should point to it)
* PostgreSQL 13+ for running the app locally (not needed for tests)
* Docker Desktop with Docker Compose, only for the Docker option
* Maven is not required: use the bundled wrapper `.\mvnw.cmd`

All commands below are for Windows PowerShell, run from the project root.

## Run locally
1. Create an empty PostgreSQL database (the app creates its own tables and never drops or resets anything):
   ```powershell
   psql -U <admin-user> -c "CREATE DATABASE hospital;"
   ```
   Alternatively point `DB_URL` at an existing database; only the tables `patients`, `doctors`, `departments`,
   `appointments`, `medical_records` and `bills` are created or altered.
2. Set the connection settings as environment variables for the current PowerShell session (never put
   credentials in source files):
   ```powershell
   $env:DB_URL      = "jdbc:postgresql://localhost:5432/hospital"
   $env:DB_USERNAME = "<user>"
   $env:DB_PASSWORD = "<password>"
   ```
3. Start the application and open http://localhost:8080:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   To build and run a jar instead:
   ```powershell
   .\mvnw.cmd -DskipTests package
   java -jar target\hospital-management-sysytem-0.0.1-SNAPSHOT.jar
   ```
Health check: http://localhost:8080/actuator/health

## Tests
```powershell
.\mvnw.cmd test
```
Unit tests (Mockito) and integration tests (MockMvc with the full Spring context) run against an in-memory H2
database configured in `src/test/resources`, so they need no PostgreSQL and never touch your data.
To run one test class: `.\mvnw.cmd test "-Dtest=PatientApiTest"` (quote `-D` arguments in PowerShell).

## Docker
```powershell
copy .env.example .env      # then edit .env: set DB_USERNAME and DB_PASSWORD (and optionally DB_NAME, APP_PORT)
docker compose up -d --build
docker compose ps           # wait for both services to be healthy
```
The app is on `http://localhost:<APP_PORT>` (default 8080; change `APP_PORT` if that port is taken).
PostgreSQL data is kept in the named volume `hms_pgdata`: `docker compose down` keeps it and only
`docker compose down -v` deletes it. The Postgres port is not published to the host.
View logs with `docker compose logs -f app`.
The image is a multi-stage build (Maven + JDK 17 build stage, Temurin 17 JRE on Alpine runtime), runs as a
non-root user and has a `HEALTHCHECK` on `/actuator/health`.

## Deploying to Applyn Cloud (from GitHub)
Local and production setups are separate: `docker-compose.yml` is for local development only (it bundles a
dev PostgreSQL). In production the app is built from the root `Dockerfile` and talks to a **separate
PostgreSQL service**; do not run a database inside the app container. `docker-compose.prod.yml` runs the
app container alone against an external database, for testing a production-style setup.

These are the values the application needs. The exact screens/fields in Applyn Cloud's console are not
documented here; map each value below onto the equivalent setting there.

1. Push this repository to GitHub (`.env` is git-ignored; only `.env.example` with placeholders is committed).
2. Create a PostgreSQL database service in Applyn Cloud with persistent storage, and note its **internal**
   hostname, port, database name, user and password.
3. Create the app service from the GitHub repository, with the repository root as the build context and
   the root `Dockerfile` as the build file (no sub-directory needed).
4. Set environment variables (as secrets where possible), using **either**:
   * `DATABASE_URL=postgres://<user>:<password>@<internal-host>:<internal-port>/<database>`, **or**
   * `DB_HOST=<internal-host>`, `DB_PORT=<internal-port>`, `DB_NAME=<database>`, `DB_USERNAME=<user>`,
     `DB_PASSWORD=<password>`

   Optional: `PORT` (default `8080`), `DB_SSLMODE=require` (only if the database requires TLS),
   `DDL_AUTO=update` (default).
5. Service settings: **container port** `8080` (or whatever `PORT` is set to), **health check path**
   `/actuator/health` (HTTP 200, body contains `"status":"UP"`), **start command**: none needed; the
   image's `ENTRYPOINT` is `java -jar /app/app.jar`.
6. Deploy, then open the public URL and verify `/actuator/health` and the dashboard.

The schema is created/extended automatically on first start (`DDL_AUTO=update`, never drops data), so the
database service only needs to exist and be empty or already contain this application's tables.
## Notes
* The application has no login/authentication yet; place it behind your platform's access control or add
  Spring Security before exposing it publicly with real patient data.
* UI styling loads Bootstrap and Bootstrap Icons from jsDelivr, so browsers need internet access.
