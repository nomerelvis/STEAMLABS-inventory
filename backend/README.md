# STEAMLabs Africa Inventory API

Spring Boot 3.5 / Java 21 REST API for inventory, stock movements, loans, events,
reimbursements, reporting, authentication, and audit records. The API is rooted at
`/api/v1`; API documentation is available at `/swagger-ui.html` and `/api-docs`
outside the production profile.

## Run locally with MySQL

Install Java 21 and MySQL 8. Create the empty `inventory_management_db` database
before starting the API, and ensure the MySQL account has permission to create and
alter tables. Do not use Docker for this local setup.

The root `.env.example` is a names-only checklist; Spring Boot does not load it.
Set the variables in the same PowerShell window that will run Gradle. The following
commands prompt for secrets without echoing them or writing them to a file:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/inventory_management_db"
$env:DB_USERNAME = Read-Host "MySQL username"
$secret = Read-Host "MySQL password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $secret).Password

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()

$secret = Read-Host "Initial admin password (8-128 chars, uppercase, lowercase, digit)" -AsSecureString
$env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $secret).Password
$env:ADMIN_USERNAME = "admin"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://127.0.0.1:5173"
$env:SPRING_PROFILES_ACTIVE = "dev"

$backendBuildDir = Join-Path $env:LOCALAPPDATA "STEAMLABS-inventory\backend-build"
.\backend\gradlew.bat -p backend "-PbackendBuildDir=$backendBuildDir" bootRun
```

If the repository is inside OneDrive and Gradle fails deleting
`build\generated\sources\headers\java\main`, keep `backendBuildDir` outside the
synced folder as above. OneDrive may represent generated directories as cloud
placeholders that Gradle cannot clean. Pass the same `-PbackendBuildDir=...`
option to other Gradle commands such as `test` or `build`.

Required variables for this local setup:

| Variable | Purpose |
| --- | --- |
| `DB_URL` | MySQL JDBC URL for `inventory_management_db` |
| `DB_USERNAME` | MySQL account name |
| `DB_PASSWORD` | MySQL account password |
| `JWT_SECRET` | At least 32 bytes; the commands above generate 32 random bytes |
| `ADMIN_PASSWORD` | Initial seeded admin password; required only when no admin exists |
| `CORS_ALLOWED_ORIGINS` | Comma-separated exact browser origins allowed by CORS; local dev defaults to localhost and 127.0.0.1 on port 5173 |

Optional variables and defaults:

| Variable | Default |
| --- | --- |
| `ADMIN_USERNAME` | `admin` |
| `ADMIN_EMAIL` | `admin@steamlabs.org` |
| `ADMIN_FULL_NAME` | `STEAMLabs Administrator` |
| `MAIL_HOST` | `localhost` |
| `MAIL_PORT` | `1025` |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Empty |
| `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS` | `false` |
| `NOTIFICATION_EMAIL` | Empty |
| `MAIL_ENABLED` | `false` (email delivery is off) |
| `ADMIN_PASSWORD_RESET` | `false` (dev profile only; see below) |
| `DEV_AUTH_BYPASS`, `VITE_DEV_AUTH_BYPASS` | `false` (opt-in local-only development bypass; see below) |
| `E2E_ADMIN_USERNAME`, `E2E_ADMIN_PASSWORD` | Set only when running the real Playwright login test |

Flyway applies `src/main/resources/db/migration/V*.sql` at startup, and Hibernate
validates the resulting schema (`ddl-auto=validate`). The API listens at
`http://localhost:8080`; health is at `/actuator/health`. Swagger UI is available
at `/swagger-ui.html` outside the production profile.

With the `dev` profile, the SMTP health check is disabled. Email delivery is also
off unless `MAIL_ENABLED=true`. Alerts are still saved in the notification table;
the application does not log notification contents or credentials.
To enable delivery later, set `MAIL_ENABLED=true` and configure `MAIL_HOST`,
`MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`,
`MAIL_SMTP_STARTTLS`, and `NOTIFICATION_EMAIL` as appropriate for your SMTP provider.
Without an SMTP recipient, alerts are still stored as in-app notifications.

To intentionally reset the configured admin password in local development, set
`ADMIN_PASSWORD_RESET=true` and `ADMIN_USERNAME` to an existing admin account
before starting with `SPRING_PROFILES_ACTIVE=dev`. The supplied `ADMIN_PASSWORD`
is validated and encoded. Reset is rejected outside `dev` and never creates a
second admin or changes another account. Turn the flag off immediately afterward.

### Optional local-only login bypass

For local development only, the login screen can be bypassed with the dev profile
and explicit opt-in flags. The backend requires the configured admin account to
already exist and be enabled; API requests run as that admin. The dev backend
binds to `127.0.0.1`. Production builds and profiles do not enable this bypass.
Do not expose the dev backend to a network, and do not use this mode for E2E tests
that verify login.

In the backend PowerShell window:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:DEV_AUTH_BYPASS = 'true'
$backendBuildDir = Join-Path $env:LOCALAPPDATA "STEAMLABS-inventory\backend-build"
.\gradlew.bat "-PbackendBuildDir=$backendBuildDir" bootRun
```

In the frontend PowerShell window:

```powershell
$env:VITE_DEV_AUTH_BYPASS = 'true'
npm run dev -- --host localhost
```

To restore normal authentication, stop both processes and unset the flags in
their respective terminals:

```powershell
Remove-Item Env:DEV_AUTH_BYPASS -ErrorAction SilentlyContinue
Remove-Item Env:VITE_DEV_AUTH_BYPASS -ErrorAction SilentlyContinue
```

### Real frontend login and inventory E2E

The Playwright inventory test uses the real API and MySQL database; it creates a
uniquely named category, item, and (if needed) storage location, then records
receive and issue movements. These records are retained in the database. Start the
backend in one PowerShell window using the settings above and leave it running.
In a second window, set the E2E login variables without displaying the password,
then run:

```powershell
Set-Location "C:\Users\ADMIN\OneDrive\Desktop\STEAMLABS Innventory\my-app"
$env:E2E_ADMIN_USERNAME = Read-Host "Admin username"
$secret = Read-Host "Admin password" -AsSecureString
$env:E2E_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $secret).Password
npm run test:e2e -- --project=chromium
```

The Vite test server starts automatically on port 5173 and proxies `/api` to the
backend on port 8080. The test requires the seeded/configured admin to be able to
log in and create catalogue items and stock movements. Never place E2E credentials
in the test source or a committed file.

Do not commit secrets. Production must set `SPRING_PROFILES_ACTIVE=prod`, provide
secrets through its secret manager, and set `CORS_ALLOWED_ORIGINS` to the sole
permitted frontend origin. Wildcard origins are rejected because credentials are
enabled for refresh-token cookies. The production profile disables Swagger and
SQL/security debug logs.

## Build and tests

```powershell
$backendBuildDir = Join-Path $env:LOCALAPPDATA "STEAMLABS-inventory\backend-build"
.\gradlew.bat "-PbackendBuildDir=$backendBuildDir" build
```

The API uses MySQL 8 and `ddl-auto=validate`; do not replace Flyway with automatic
schema updates. Tests are designed to run without Docker.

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
