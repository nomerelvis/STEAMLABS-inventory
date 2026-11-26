# STEAMLabs Africa Inventory API

Spring Boot 3.5 / Java 21 REST API for inventory, stock movements, loans, events,
reimbursements, reporting, authentication, and audit records. The API is rooted at
`/api/v1`; API documentation is available at `/swagger-ui.html` and `/api-docs`
outside the production profile.

## Run locally

1. Install Docker Compose and Java 21.
2. Copy `.env.example` to `.env`, replace every placeholder with unique secrets, and
   use a JWT secret containing at least 32 random bytes.
3. From this directory run `docker compose up --build`.
4. The API listens on `http://localhost:8080`; health is at `/actuator/health`.
   Flyway applies schema migrations at startup. The first ADMIN is initialized from
   `ADMIN_USERNAME`, `ADMIN_EMAIL`, `ADMIN_FULL_NAME`, and `ADMIN_PASSWORD`.

Do not commit `.env`. Production must set `SPRING_PROFILES_ACTIVE=prod`, provide
secrets through its secret manager, and set `FRONTEND_ORIGIN` to the sole permitted
browser origin. The production profile disables Swagger and SQL/security debug logs.

The database uses a named Docker volume. Back up the MySQL volume regularly with an
encrypted, off-host backup process and periodically verify restoration; choose the
retention schedule according to STEAMLabs policy.

## Build and tests

```powershell
.\gradlew.bat build
```

Testcontainers integration tests require Docker. The API uses MySQL 8 and
`ddl-auto=validate`; do not replace Flyway with automatic schema updates.

## Security and data boundaries

- There is no public registration. Administrators create users.
- Access JWTs are short-lived; refresh tokens are rotated, stored as SHA-256 hashes,
  and sent only in a secure, HttpOnly, SameSite=Strict cookie.
- Item quantities are changed only by immutable movement records. Transfer updates
  both stock levels in one transaction, and insufficient stock returns 422.
- Reimbursement claims store claimant name/reference, status, amount and a payment
  reference only. They never accept banking or mobile-money details.
- Teacher registration, teacher master data and attendance are out of scope.

The MIT license and notice from the specified Stock_Management base are retained.
