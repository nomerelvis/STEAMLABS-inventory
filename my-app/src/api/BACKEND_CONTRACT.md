# Backend API contract

The React app calls the Spring Boot API under `/api/v1`. During development,
Vite proxies `/api` to `http://localhost:8080`. All API endpoints below use
JSON unless a report is explicitly requested as CSV. Paginated endpoints
accept zero-based `page` and `size` (default `0` and `20`) and return:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

The frontend adapts this to its one-based `Page<T>` representation. Requests
are authenticated with a bearer access token; refresh uses an HTTP-only
`refreshToken` cookie. Backend role checks are authoritative.

## Authentication

- `POST /auth/login`: `{ "username": string, "password": string }`.
  Returns `{ accessToken, tokenType, expiresIn, user }`; `user` contains
  `{ id, username, email, fullName, role, enabled }`.
- `POST /auth/refresh`: no JSON body; uses the refresh cookie and returns the
  same token response.
- `POST /auth/logout`: no JSON body; invalidates and expires the refresh cookie.

The frontend login form and API both require the account username; email is
not accepted as a substitute.

## Inventory and stock

- `GET /items?page=&size=&sort=&search=` returns paginated item DTOs:
  `{ id, name, sku, type, unit, reorderLevel, photoPath, active, categoryId,
  categoryName, supplierId, supplierName }`. `GET /items/{id}` returns one.
- `POST /items` and `PUT /items/{id}` accept
  `{ name, sku, type, unit, reorderLevel, photoPath?, categoryId?, supplierId? }`.
  The frontend resolves or creates a category from its category-name field.
- `PUT /items/{id}/archive` archives an item and returns `204`.
- `GET /items/low-stock` returns stock-level DTOs.
- `GET /categories?page=&size=` and `POST /categories` accept
  `{ name, description? }`; `PUT /categories/{id}` has the same body.
- `GET /suppliers?page=&size=` and `POST /suppliers` accept
  `{ name, description?, contactDetails? }`; `PUT /suppliers/{id}` has the
  same body.
- `GET /locations?page=&size=` and `GET /locations/{id}` return
  `{ id, name, type, county, active }`. `POST /locations` and
  `PUT /locations/{id}` accept `{ name, type, county?, active? }`.
  `GET /locations/{id}/stock` returns a list of stock-level DTOs:
  `{ itemId, itemName, sku, locationId, locationName, quantity, reorderLevel }`.
- `GET /stock/movements?page=&size=&itemId=` returns a page of movement DTOs:
  `{ id, itemId, itemName, fromLocationId, toLocationId, type, quantity,
  adjustmentDirection, unitCost, referenceId, reason, performedById, createdAt }`.
- `GET /stock/levels?page=&size=&locationId=` returns paginated stock-level
  DTOs with the fields listed above.
- `POST /stock/receive` accepts
  `{ itemId, locationId, quantity, unitCost?, referenceId?, notes? }`.
- `POST /stock/issue` and `/stock/return` accept
  `{ itemId, locationId, quantity, referenceId?, notes? }`.
- `POST /stock/adjust` accepts
  `{ itemId, locationId, quantity, direction: "INCREASE" | "DECREASE",
  reason, referenceId? }`.
- `POST /stock/transfer` accepts
  `{ itemId, fromLocationId, toLocationId, quantity, referenceId?, notes? }`.
  Stock-changing operations return a movement DTO and use `201`.

## Loans and events

- `GET /loans?page=&size=` and `GET /loans/overdue?page=&size=` return pages
  of loan DTOs. `POST /loans` accepts
  `{ itemId, assetUnitId?, quantity, borrowerUserId?, eventId?, dueAt,
  issuedFromLocationId }`. Provide an event ID or borrower ID as appropriate.
- `POST /loans/{id}/return` optionally accepts
  `{ condition?, returnedToLocationId? }` and returns a loan DTO.
- `GET /assets` returns a list of asset DTOs.
  `POST /assets` accepts `{ itemId, assetTag, condition }`.
- `GET /events?page=&size=` returns event DTOs.
  `POST /events` and `PUT /events/{id}` accept
  `{ name, type, startsAt, endsAt, venue, county?, organiser, status? }`.
- `GET /events/{id}` returns `{ event, equipment }`.
  `GET /events/{id}/equipment` returns equipment DTOs.
  `POST /events/{id}/equipment` accepts `{ itemId, plannedQuantity }`.
  `POST /events/{id}/close` optionally accepts
  `{ overrideOutstanding?, reason? }`.

## Reimbursements, users, audit, and reports

- `GET /reimbursements?page=&size=&status=&eventId=` returns claim pages.
  `POST /reimbursements` accepts
  `{ eventId, claimantName, claimantReference?, category, amount, currency,
  receiptPath? }`.
- `PUT /reimbursements/{id}/approve` has no body.
  `PUT /reimbursements/{id}/reject` accepts `{ reason }`.
  `PUT /reimbursements/{id}/mark-paid` accepts `{ paymentReference }`.
- `GET /users?page=&size=&sort=` returns pages of user summaries.
  `POST /users` accepts `{ username, email, password, fullName, role }`.
  `GET /users/{id}`, `PUT /users/{id}` (body `{ email, fullName }`),
  `PUT /users/{id}/role` (body `{ role }`), and
  `PUT /users/{id}/enabled` (body `{ enabled }`) are admin operations.
  `GET /users/me` and `PUT /users/me` (body `{ email, fullName }`) access
  the current user's profile.
- `GET /audit-logs?page=&size=` returns paginated audit entries.
- `GET /dashboard/summary` returns
  `{ totalItems, lowStock, overdueLoans, upcomingEvents,
  claimsAwaitingApproval, recentAlerts }`.
- `GET /reports/stock?format=json|csv`, `/reports/loans?format=json|csv`,
  `/reports/events/{id}?format=json|csv`, and
  `/reports/reimbursements?format=json|csv` return report data.
  Loan and reimbursement reports also accept `from`, `to`, and `status`.

The UI's item summary quantity is not a field in the item response; on-hand
balances come from the stock-level endpoints. The frontend does not expose
every backend endpoint (for example supplier and asset management).
