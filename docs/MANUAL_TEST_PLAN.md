# OrderPulse Manual Test Plan

Use this QA checklist after deploying `orderpulse.war` to Tomcat 10.1 + MySQL 8 (or via `docker-compose up --build`).

| ID | Feature / Scenario | Preconditions / Steps | Expected Result |
|---|---|---|---|
| TC-01 | User Registration | Open `/register`, enter valid Name, unique Email, Password (`>= 8` chars) + matching Confirm Password, submit. | Redirects to `/login?registered=true`; new `USER` row created with BCrypt hash in `users` table. |
| TC-02 | Registration Validation | Submit `/register` with invalid email, short password (`< 8`), or mismatched passwords. | HTTP 400; stays on `/register` with safe field validation error; no DB row inserted. |
| TC-03 | Login Success & Session Fixation | Sign in at `/login` with `user@orderpulse.demo` / `User@123`. | Redirects to `/dashboard`; new `JSESSIONID` issued (`HttpOnly`, `SameSite=Lax`); CSRF token rotated. |
| TC-04 | Login Failure | Sign in with wrong password at `/login`. | HTTP 401; message `"Invalid email or password."`; `LoginFailed` event logged without credentials. |
| TC-05 | Unauthenticated Access | Open `/orders` or `GET /api/orders` while logged out. | Web redirects to `/login`; API returns HTTP 401 JSON `{"error": "...", "status": 401}`. |
| TC-06 | Create Order | Open `/orders/create`, enter Customer, Product, Qty `2`, Amount `150.00`, submit. | Redirects to `/orders/view?id=...`; order status is `CREATED`; 1st row in `order_status_history` (`NULL -> CREATED`). |
| TC-07 | Pagination, Filter, Search | Sign in as `admin@orderpulse.demo` (12 seeded orders). Open `/orders`, test page 2, filter `PROCESSING`, search ID `1001`. | Page 1 shows 10 rows, Page 2 shows 2 rows; status filter & ID search return exact matches. |
| TC-08 | Role Isolation (RBAC) | Sign in as `user@orderpulse.demo` (owner of 1001..1006) and request `/orders/view?id=1007` (owned by Priya). | HTTP 403 custom error page (`403.jsp`) or JSON 403 on `/api/orders/1007`. |
| TC-09 | Allowed Status Transitions | As ADMIN, move order from `CREATED` -> `PROCESSING` -> `SHIPPED` -> `DELIVERED`. | Each step updates `orders.status` and appends a row to `order_status_history` atomically. |
| TC-10 | Disallowed Status Transition | Attempt `PATCH /api/orders/{id}/status` with `{"status":"SHIPPED"}` while order is `CREATED`. | HTTP 409 JSON `{"error": "Invalid status transition...", "status": 409}`; `InvalidStatusTransition` event logged. |
| TC-11 | Cancel Order | As `USER`, cancel own `CREATED` order via UI Cancel button or `DELETE /api/orders/{id}`. | Status becomes `CANCELLED`; `OrderCancelled` event logged; further edits/transitions blocked (409). |
| TC-12 | CSRF Protection | Send `POST /api/orders` with valid session cookie but missing/wrong `X-CSRF-Token`. | HTTP 403 JSON `{"error": "Invalid or missing CSRF token.", "status": 403}`. |
| TC-13 | Invalid Order ID (404) | Visit `/orders/view?id=999999` or `GET /api/orders/999999`. | Custom `404.jsp` or JSON `404`. |
| TC-14 | Health & DB Failure (503) | Visit `/health` normally, then stop MySQL and visit `/health` or `/orders`. | `200 {"status":"UP"}` when DB up; `503` safe message (`503.jsp` / JSON 503) when DB down. |
| TC-15 | Azure Demo Mode | With `DEMO_MODE=true` as ADMIN, run all 6 triggers on `/dashboard` or `scripts/run-azure-demo.ps1`. | Returns 201, 400, 404, 500, 200 (2.5s), 503 cleanly without leaking stack traces. |
