# A3SoftJavaBackend

Spring Boot 3.3.x backend for the A3SoftSolutions Angular 16 frontend.

## Tech Stack
- Java 17
- Spring Boot 3.3.5
- Maven (with Maven Wrapper `mvnw` / `mvnw.cmd`)
- MySQL 8
- Spring Data JPA
- Spring Security + JWT (HS256, `jjwt` 0.12.6)
- BCrypt password & OTP hashing
- Spring Mail (Mailpit in `dev`, SMTP via environment variables in `prod`)

## Required Environment Variables
See `.env.example` for the full list. Never commit real credentials.
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (Base64-encoded, minimum 256 bits / 32 bytes)
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`

## Local Build & Test
```powershell
.\mvnw.cmd test
.\mvnw.cmd package -DskipTests
```

## Docker Build
```powershell
docker build -t a3soft-backend .
```

## API Endpoints
- `POST /api/auth/signup`
- `POST /api/auth/login`
- `POST /api/auth/forgot-password`
- `POST /api/auth/verify-otp`
- `POST /api/auth/reset-password`
- `GET /api/users/me` (Bearer JWT)
- `PUT /api/users/me` (Bearer JWT)
- `GET /actuator/health`
