# Smart Hospital Management System

Spring Boot (Java 17) API in `backend/`, React + Vite app in `frontend/`. The design and feature split are in [PLAN.md](PLAN.md).

## Run

Backend, on http://localhost:8080 (needs JDK 17 or newer):

```
cd backend
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

Frontend, on http://localhost:5173 (needs Node 22.12 or newer):

```
cd frontend
npm install
npm run dev
```

Or run both with Docker: `docker compose up --build`

## Sample logins

| Role | Email | Password |
|---|---|---|
| Patient | patient@hospital.com | Patient@123 |
| Doctor | doctor@hospital.com | Doctor@123 |
| Admin | admin@hospital.com | Admin@123 |

The database is in memory: every backend restart resets it to the sample data. The sample accounts are for demos only.

## Check

```
cd backend && ./mvnw verify
cd frontend && npm run build
```
