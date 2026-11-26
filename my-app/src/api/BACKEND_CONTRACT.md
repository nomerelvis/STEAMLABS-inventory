# Frontend backend contract

The React app expects the Spring Boot service at `/api/v1` through the Vite
development proxy (`http://localhost:8080`). No backend implementation or API
schema was present when this frontend was built. The route names and JSON
shapes below are the frontend adapter contract and must be checked against the
backend before integration. Update `apiRoutes` and the response types/adapters
in this directory if the backend differs.

## Authentication

- `POST /auth/login` accepts `{ "email": string, "password": string }` and
  returns `{ "accessToken": string, "user": User }`.
- `POST /auth/refresh` uses a secure refresh cookie and returns the same
  session shape. It is called once after a `401`; the original request is
  retried once. The access token stays in memory.
- `POST /auth/logout` invalidates the refresh cookie.
- `User` is `{ id, name, email, role }`; role is `ADMIN`, `STORE_KEEPER`,
  `EVENTS_OFFICER`, or `INSTRUCTOR`.

## Inventory and operations

Collection endpoints accept `page`, `pageSize`, and optional `search` and
`status` query parameters. Collection responses use
`{ items: T[], page, pageSize, totalItems }`.

- `GET /dashboard`
- `GET /items`, `GET /items/{id}`, `POST /items`, `PUT /items/{id}`,
  `POST /items/{id}/archive`
- `GET /stock/movements`, `POST /stock/movements`. A movement includes an
  item ID, movement type, positive quantity, reference, and source/destination
  location IDs for transfers. Stock is never updated directly by this UI.
- `GET /locations`, `GET /locations/{id}`. Detail contains the location and
  stock items assigned there.
- `GET /loans`, `POST /loans`, `POST /loans/{id}/check-in`
- `GET /events`, `GET /events/{id}`. Event detail includes its equipment plan.
- `GET /reimbursements`, `POST /reimbursements/{id}/approve`,
  `POST /reimbursements/{id}/reject`, `POST /reimbursements/{id}/pay`.
  The pay request contains a payment reference only. The frontend must never
  handle bank or mobile-money account details.
- `GET /reports/inventory.csv` returns `text/csv`.
- `GET /admin/users`, `POST /admin/users`, `GET /admin/audit`

The current UI expects camelCase JSON fields matching the interfaces in
`types.ts` (for example `reorderLevel`, `createdAt`, and `equipmentPlan`).
Backend role checks remain authoritative; route guards and hidden actions are
only user-interface controls.
