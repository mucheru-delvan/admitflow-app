# AdmitFlow

Admissions system: applications, eligibility and allotment.

## Stack

Java 21, Spring Boot (Maven), PostgreSQL with Flyway, React + TypeScript (Vite), Docker Compose, GitHub Actions.

## Prerequisites

JDK 21, Docker, Node.js 22, Git.

## Run it locally

1. Start the database (stop any local PostgreSQL first, because port 5432 must be free):

   ```bash
   docker compose up -d
   docker compose ps   # STATUS should say (healthy)
   ```

2. Start the API:

   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```

   Check it: `curl localhost:8080/actuator/health` returns `{"status":"UP"}`.

3. Start the front end:

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

   Open http://localhost:5173.

## Run the tests

```bash
cd backend
./mvnw test
```

Tests start their own PostgreSQL with Testcontainers, so Docker must be running.

## Configuration

The API reads `DB_URL`, `DB_USER` and `DB_PASSWORD` from environment variables. The defaults in `application.properties` are for local development only. Never commit real passwords or keys.

## Team workflow

- Never commit straight to `main`.
- Make a branch per task, for example `task/login-page`.
- Open a pull request and get one teammate's review before merging.
