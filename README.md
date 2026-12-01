# STEAMLabs Inventory

A full-stack inventory and operations management system for STEAMLabs Africa. The application tracks catalogue items, stock across locations, asset units, loans, events, reimbursement claims, reports, notifications, audit logs, and role-based administration.

The repository contains:

- **`my-app/`** — React 19 and TypeScript single-page application built with Vite
- **`backend/`** — Spring Boot 3.5 REST API using Java 21 and MySQL 8

## Features

### Inventory and stock

- Manage item categories, suppliers, items, and storage locations
- Record stock receipts and issues with reference information
- Transfer stock between locations in an atomic transaction
- Maintain immutable stock-movement history
- Prevent stock-changing operations that would create insufficient balances
- Track low-stock indicators and inventory alerts

### Asset and loan management

- Register individual asset units with asset tags
- Issue quantity- or unit-based loans to borrowers or events
- Set due dates and track overdue loans
- Record returns and returned-item condition
- View loan and equipment details

### Events and reimbursements

- Create and manage events, venues, organisers, dates, status, and equipment plans
- Add planned equipment to events
- Close events and review outstanding equipment
- Submit reimbursement claims by category and event
- Move claims through approval, rejection, and payment workflows

### Reporting and administration

- Generate stock, loan, event, and reimbursement reports in JSON or CSV
- View dashboard totals for stock, loans, events, claims, and alerts
- Manage application users, roles, account status, and profiles
- Review audit logs for important operations
- Configure in-app and optional email notifications

## User roles

| Role | Intended access |
| --- | --- |
| `ADMIN` | Full administration and all operational modules |
| `STORE_KEEPER` | Inventory, stock, locations, loans, and operational reports |
| `EVENTS_OFFICER` | Events, loan-related activity, reimbursements, and reports |
| `VIEWER` | Read-only access to permitted inventory pages |

The frontend protects routes according to role and the backend performs separate server-side authorization checks.

## Technology stack

### Frontend

- React 19
- TypeScript 7
- Vite 8
- React Router 7
- TanStack React Query 5
- React Hook Form 7
- Zod 4
- Tailwind CSS 4
- STEAMLabs UI
- Vitest and Testing Library
- Playwright

### Backend

- Java 21
- Spring Boot 3.5
- Spring Security
- Spring Data JPA
- Flyway database migrations
- MySQL 8
- JWT access and refresh authentication
- Spring Mail
- Spring Actuator
- SpringDoc OpenAPI / Swagger UI
- Gradle
- Docker and Docker Compose

## Project structure

```text
STEAMLABS-inventory/
├── my-app/                 # React frontend
│   ├── src/
│   │   ├── api/            # API clients and backend contract
│   │   ├── auth/           # Authentication provider and access control
│   │   ├── components/     # Reusable interface components
│   │   └── pages/          # Routed application pages
│   ├── e2e/                # Playwright end-to-end tests
│   └── package.json
├── backend/                # Spring Boot REST API
│   ├── src/main/java/      # Application source code
│   ├── src/main/resources/
│   │   ├── db/migration/   # Flyway SQL migrations
│   │   └── application*.yml
│   ├── compose.yaml        # MySQL and API containers
│   ├── Dockerfile
│   └── build.gradle
├── .env.example            # Root environment-variable checklist
└── README.md
```

## Prerequisites

Choose either the local development setup or Docker Compose for the backend.

- **Node.js 20 or later** and npm
- **Java 21**
- **MySQL 8** for local backend development
- **Docker Desktop** with Compose, if using containers
- A modern browser such as Chromium, Chrome, Edge, or Firefox

## Quick start

### 1. Clone the repository

```bash
git clone https://github.com/nomerelvis/STEAMLABS-inventory.git
cd STEAMLABS-inventory
```

### 2. Start MySQL and the API

Create a MySQL database named `inventory_management_db`, then open an environment-configured terminal in the repository root and set the required variables.

PowerShell example:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/inventory_management_db"
$env:DB_USERNAME = Read-Host "MySQL username"
$env:DB_PASSWORD = Read-Host "MySQL password"

$bytes = New-Object byte[] 32
$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$random.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$random.Dispose()

$env:ADMIN_PASSWORD = Read-Host "Initial admin password"
$env:ADMIN_USERNAME = "admin"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://127.0.0.1:5173"
$env:SPRING_PROFILES_ACTIVE = "dev"

cd backend
.\gradlew.bat bootRun
```

On Linux or macOS:

```bash
cd backend
export DB_URL="jdbc:mysql://localhost:3306/inventory_management_db"
export DB_USERNAME="steamlabs_app"
export DB_PASSWORD="your-mysql-password"
export JWT_SECRET="replace-with-a-random-secret-of-at-least-32-bytes"
export ADMIN_PASSWORD="replace-with-a-strong-admin-password"
export CORS_ALLOWED_ORIGINS="http://localhost:5173,http://127.0.0.1:5173"
export SPRING_PROFILES_ACTIVE="dev"
./gradlew bootRun
```

The API is then available at:

- API base: `http://localhost:8080/api/v1`
- Health: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/api-docs`

Flyway applies migrations automatically. Hibernate is configured for schema validation rather than automatic schema updates.

### 3. Start the frontend

In a second terminal:

```bash
cd my-app
npm ci
npm run dev -- --host localhost
```

Open `http://localhost:5173`. Vite proxies `/api` requests to `http://localhost:8080`.

## Docker Compose

The backend directory includes a Compose setup for MySQL and the API.

```bash
cd backend
cp .env.example .env
```

Update `backend/.env` with strong, unique values. At minimum, set:

- `DB_USERNAME`
- `DB_PASSWORD`
- `MYSQL_ROOT_PASSWORD`
- `JWT_SECRET`
- `ADMIN_PASSWORD`
- `CORS_ALLOWED_ORIGINS`

Then start the services:

```bash
docker compose up --build
```

The API listens on port `8080` and MySQL on port `3306`. The Compose setup persists MySQL data in an `inventory-mysql` volume.

Stop the stack with:

```bash
docker compose down
```

Add `-v` to remove the MySQL data volume:

```bash
docker compose down -v
```

## Environment variables

| Variable | Required | Default / purpose |
| --- | --- | --- |
| `DB_URL` | Yes outside Compose | JDBC URL of the MySQL database |
| `DB_USERNAME` | Yes | Database application user |
| `DB_PASSWORD` | Yes | Database application password |
| `JWT_SECRET` | Yes | Secret used to sign JWTs; use at least 32 random bytes |
| `ADMIN_PASSWORD` | Initial setup | Seeded administrator password |
| `CORS_ALLOWED_ORIGINS` | Production | Comma-separated exact frontend origins |
| `ADMIN_USERNAME` | No | `admin` |
| `ADMIN_EMAIL` | No | `admin@steamlabs.org` |
| `ADMIN_FULL_NAME` | No | `STEAMLabs Administrator` |
| `SPRING_PROFILES_ACTIVE` | No | Spring profile, commonly `dev` or `prod` |
| `MAIL_HOST` | No | `localhost` |
| `MAIL_PORT` | No | `1025` |
| `MAIL_USERNAME` | No | SMTP username |
| `MAIL_PASSWORD` | No | SMTP password |
| `MAIL_SMTP_AUTH` | No | `false` |
| `MAIL_SMTP_STARTTLS` | No | `false` |
| `NOTIFICATION_EMAIL` | No | Optional recipient for email notifications |
| `MAIL_ENABLED` | No | `false` |
| `DEV_AUTH_BYPASS` | No | Local development-only backend authentication bypass |
| `VITE_DEV_AUTH_BYPASS` | No | Local development-only frontend authentication bypass |

Never commit real credentials or JWT secrets. `.env.example` is a variable checklist and is not automatically loaded by Spring Boot.

## Authentication and authorization

- Public user registration is not provided; administrators create accounts.
- Access tokens are short-lived.
- Refresh tokens are rotated and stored only as SHA-256 hashes.
- Refresh tokens are sent through a secure, HttpOnly, `SameSite=Strict` cookie.
- Passwords are stored as password hashes.
- Backend endpoints enforce role and permission checks independently of the frontend.

## API overview

The REST API is rooted at `/api/v1`. Important resource areas include:

- `/auth` — login, refresh, logout, and password operations
- `/catalog/categories` — item categories
- `/catalog/suppliers` — suppliers
- `/catalog/items` — inventory items
- `/locations` — storage locations
- `/stock` — stock movements and transfers
- `/assets` — individual asset units
- `/loans` — loan issue and return workflows
- `/events` — events and planned equipment
- `/reimbursements` — reimbursement claims
- `/users` — user and profile administration
- `/audit-logs` — audit history
- `/dashboard/summary` — dashboard metrics
- `/reports` — JSON and CSV reports

For request and response shapes, use Swagger outside production or read `my-app/src/api/BACKEND_CONTRACT.md`.

## Testing

### Frontend unit and component tests

```bash
cd my-app
npm run test:run
```

Watch mode:

```bash
npm run test
```

### Frontend end-to-end tests

Playwright starts Vite automatically on port `5173`. E2E tests require the backend and MySQL database to be running and an enabled administrator account to exist.

Set credentials only in the shell environment:

```bash
cd my-app
export E2E_ADMIN_USERNAME="admin"
export E2E_ADMIN_PASSWORD="your-admin-password"
npm run test:e2e -- --project=chromium
```

PowerShell:

```powershell
cd my-app
$env:E2E_ADMIN_USERNAME = "admin"
$env:E2E_ADMIN_PASSWORD = Read-Host "Admin password"
npm run test:e2e -- --project=chromium
```

The inventory E2E test creates database records and retains them; use a dedicated test database rather than production data.

Install Chromium for Playwright if it is not already available:

```bash
npx playwright install chromium
```

### Backend tests

```bash
cd backend
./gradlew test
```

On Windows:

```powershell
cd backend
.\gradlew.bat test
```

Backend tests use MySQL-compatible test containers where required.

## Production build

### Frontend

```bash
cd my-app
npm ci
npm run build
npm run preview
```

The static production files are written to `my-app/dist/`.

### Backend

```bash
cd backend
./gradlew bootJar
```

The executable JAR is written to `backend/build/libs/`.

Build the container image:

```bash
cd backend
docker build -t steamlabs-inventory-api .
```

In production:

- Use `SPRING_PROFILES_ACTIVE=prod`
- Supply secrets through a secret manager or deployment environment
- Set `CORS_ALLOWED_ORIGINS` to the exact deployed frontend origin
- Do not enable wildcard CORS or development authentication bypass
- Use HTTPS and secure refresh-token cookies
- Deploy a managed or persistent MySQL 8 database
- Keep Flyway migrations as the schema-management mechanism
- Restrict Swagger and debugging exposure if the API is external

## Development authentication bypass

The backend and frontend each support an opt-in development-only authentication bypass.

Backend:

```bash
export DEV_AUTH_BYPASS=true
export SPRING_PROFILES_ACTIVE=dev
```

Frontend:

```bash
export VITE_DEV_AUTH_BYPASS=true
npm run dev -- --host localhost
```

The bypass requires an existing enabled admin account and must never be used against production or exposed to untrusted networks. Clear both environment variables before restoring normal login.

## Security notes

- Item quantities should be changed only through stock movement or transfer operations.
- Stock movements are intended to be immutable and support an audit trail.
- Insufficient stock is rejected rather than producing negative inventory.
- Reimbursement records are limited to operational and payment-reference information.
- Do not commit database credentials, JWT secrets, SMTP credentials, or E2E passwords.
- Production CORS, cookie, and JWT settings should be reviewed as part of deployment.

## Contributing

1. Create a feature branch from `main`.
2. Keep frontend and backend changes scoped to one feature where possible.
3. Add or update tests for changed behavior.
4. Run frontend tests/build and backend tests/build before opening a pull request.
5. Never commit secrets or live database dumps.

## License

The backend project retains the MIT license and notice from its original Stock_Management base. The repository currently has no single license file at the root, so confirm licensing requirements before redistributing the complete application.
