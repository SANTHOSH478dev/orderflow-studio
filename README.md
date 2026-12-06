# OrderPulse – Order Management & Cloud Monitoring Platform

> **Disclaimer:** OrderPulse is a **demonstration** order management system built for learning Java full-stack engineering and Azure cloud monitoring. It does **not** process real payments or store real customer personal data.

OrderPulse demonstrates a clean, beginner-friendly **Jakarta Servlet 6 + JSP/JSTL + JDBC (HikariCP) + MySQL 8** web application with role-based access control, transactional status history, REST-style JSON APIs, JUnit 5 + Mockito unit tests, Docker Compose, GitHub Actions CI, and **Azure Monitor / Application Insights (OpenTelemetry Java Agent)** integration.

A companion **Phase 2 Spring Boot REST module** is included in [`orderpulse-spring/`](./orderpulse-spring/README.md) so you can compare classic Servlets/JDBC directly with Spring Boot + Spring Data JPA.

---

## Architecture Overview

```mermaid
flowchart LR
    Browser["Browser / REST Client"] --> Filters["Filters: CorrelationId -> SecurityHeaders -> Auth -> CSRF"]
    Filters --> Web["Web Servlets (JSP/JSTL Views)"]
    Filters --> Api["JSON API Servlets (/api/*, /health)"]
    Web --> Services["Service Layer (AuthService, OrderService, TelemetryService)"]
    Api --> Services
    Services --> DAOs["DAO Layer (JdbcUserDao, JdbcOrderDao + PreparedStatement)"]
    DAOs --> Pool["HikariCP Connection Pool"]
    Pool --> MySQL[("MySQL 8: orderpulse_db")]
    Services -.->|"OpenTelemetry Logs Bridge (customEvents)"| Agent["Application Insights Java Agent 3.7.10"]
    Agent -.->|"HTTPS (when configured)"| Azure["Azure Monitor / Application Insights"]
```

---

## Technology Stack

- **Language & Runtime:** Java 17, Apache Tomcat 10.1 (WAR packaging)
- **Web & View:** Jakarta Servlet 6.0, JSP 3.1, JSTL 3.0, Bootstrap 5, Chart.js
- **Database:** MySQL Community Server 8.x, JDBC (`PreparedStatement`), HikariCP 5.1
- **Security:** BCrypt (`at.favre.lib:bcrypt`), CSRF token filter, session fixation rotation, `HttpOnly` + `SameSite=Lax` cookies, CSP & security headers, `<c:out>` output encoding
- **JSON & Logging:** Jackson 2.18, SLF4J 2 + Logback 1.5 (with `correlationId` MDC)
- **Cloud Monitoring:** Azure Monitor OpenTelemetry Java Agent (`3.7.10`) + `opentelemetry-api` custom events
- **Testing & DevOps:** JUnit 5, Mockito 5, H2 (offline MySQL-mode DAO tests), Docker + `docker-compose`, GitHub Actions CI

---

## Database Schema & ER Diagram

Database name: `orderpulse_db` ([`database/schema.sql`](./database/schema.sql), [`database/sample-data.sql`](./database/sample-data.sql))

```mermaid
erDiagram
    USERS ||--o{ ORDERS : "creates (created_by)"
    ORDERS ||--o{ ORDER_STATUS_HISTORY : "tracks (order_id)"
    USERS ||--o{ ORDER_STATUS_HISTORY : "changes (changed_by)"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        enum role
        timestamp created_at
    }
    ORDERS {
        bigint id PK
        varchar customer_name
        varchar product_name
        int quantity
        decimal total_amount
        enum status
        timestamp created_at
        timestamp updated_at
        bigint created_by FK
    }
    ORDER_STATUS_HISTORY {
        bigint id PK
        bigint order_id FK
        enum old_status
        enum new_status
        bigint changed_by FK
        timestamp changed_at
    }
```

### Order Status Rules
`CREATED` → `PROCESSING` or `CANCELLED`  
`PROCESSING` → `SHIPPED` or `CANCELLED`  
`SHIPPED` → `DELIVERED`  
`DELIVERED` and `CANCELLED` are **final** states. Any invalid transition throws `InvalidStatusTransitionException` (HTTP `409`) and emits an `InvalidStatusTransition` business event.

---

## Quick Start

### Option 1: Docker Compose (Recommended)
1. Copy `.env.example` to `.env` and set passwords:
   ```bash
   cp .env.example .env
   ```
2. Start MySQL 8 and Tomcat 10.1 together:
   ```bash
   docker compose up --build
   ```
3. Open `http://localhost:8080`
   - **Demo Admin:** `admin@orderpulse.demo` / `Admin@123`
   - **Demo User:** `user@orderpulse.demo` / `User@123`

### Option 2: Local Maven + Tomcat 10.1 + MySQL 8
1. Run `database/schema.sql` and `database/sample-data.sql` on your MySQL 8 server.
2. Export environment variables (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, optionally `DEMO_MODE=true` and `APPLICATIONINSIGHTS_CONNECTION_STRING`).
3. Build and test:
   ```bash
   mvn clean verify
   ```
4. Deploy `target/orderpulse.war` to Tomcat 10.1 `webapps/` (copy `azure/setenv.sh` or `azure/setenv.bat` to Tomcat `bin/` if using the Application Insights agent).

---

## Screenshots

- *Dashboard (KPI Cards, Chart.js Breakdown & Recent Orders)*: `docs/screenshots/dashboard.png` *(placeholder — capture after running locally)*
- *Orders Table (Search, Status Filter & Pagination)*: `docs/screenshots/orders.png` *(placeholder)*
- *Order Details & Audit History Timeline*: `docs/screenshots/order-details.png` *(placeholder)*
- *Azure Application Insights Failures / Custom Events*: `docs/screenshots/app-insights.png` *(placeholder)*

---

## REST-Style JSON API Reference

All `/api/*` endpoints (except `/api/auth/login`, `/api/auth/register`, `/api/auth/csrf`, and `/health`) require an authenticated session. Mutating calls (`POST`, `PUT`, `PATCH`, `DELETE`) require the `X-CSRF-Token` header returned on login or from `GET /api/auth/csrf`.

Errors use a consistent JSON format:
```json
{ "error": "Invalid status transition from CREATED to SHIPPED.", "status": 409 }
```

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| `POST` | `/api/auth/login` | Sign in with `{"email","password"}` (returns `user` + `csrfToken`) | `200 OK` |
| `POST` | `/api/auth/register` | Register standard `USER` account | `201 Created` |
| `GET` | `/api/auth/csrf` | Get current session CSRF token | `200 OK` |
| `GET` | `/api/orders?page=1&size=10&status=CREATED&orderId=` | Paginated, filtered orders (USER: own; ADMIN: all) | `200 OK` |
| `GET` | `/api/orders/{id}` | Get order details + `history` list | `200 OK` / `403` / `404` |
| `POST` | `/api/orders` | Create order (`customerName`, `productName`, `quantity`, `totalAmount`) | `201 Created` / `400` |
| `PUT` | `/api/orders/{id}` | Update order details (when `CREATED` or `PROCESSING`) | `200 OK` / `400` / `409` |
| `PATCH` | `/api/orders/{id}/status` | Transition status (`{"status":"PROCESSING"}`) | `200 OK` / `403` / `409` |
| `DELETE` | `/api/orders/{id}` | Cancel order (`CANCELLED`) | `200 OK` / `403` / `409` |
| `GET` | `/api/dashboard/summary` | Totals & status counts + recent 5 orders | `200 OK` |
| `GET` | `/health` | App & MySQL database health check | `200 OK` / `503` |

---

## Azure Monitor & Application Insights

> **Status:** Configured for Application Insights Java Agent `3.7.10` (`azure/applicationinsights.json`, `azure/setenv.sh`, `TelemetryService.java`) — **configured but untested** against a live Azure resource in this environment.

- Connection string is supplied via `APPLICATIONINSIGHTS_CONNECTION_STRING` (never committed to Git).
- Custom business events emitted via OpenTelemetry Logs Bridge (`microsoft.custom_event.name`) without PII:
  `OrderCreated`, `OrderUpdated`, `OrderCancelled`, `InvalidOrderRequest`, `InvalidStatusTransition`, `LoginFailed`.
- Protected demo triggers (`/api/demo/*`, enabled only when `DEMO_MODE=true` and signed in as `ADMIN`): see [`azure/kql-queries-and-alerts.md`](./azure/kql-queries-and-alerts.md) for all 6 scenarios, 6 KQL queries, and the failed-requests Azure Monitor Alert Rule.
- Azure App Service deployment steps: [`docs/AZURE_DEPLOYMENT.md`](./docs/AZURE_DEPLOYMENT.md).

---

## Testing

```bash
# Run unit tests (JUnit 5 + Mockito) and DAO integration tests (H2 MySQL-mode fallback locally)
mvn clean verify

# Run DAO integration tests against a real MySQL 8 instance
TEST_DB_URL="jdbc:mysql://localhost:3306/orderpulse_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
TEST_DB_USER="orderpulse_user" \
TEST_DB_PASSWORD="your_password" \
mvn clean verify
```

- Manual QA checklist: [`docs/MANUAL_TEST_PLAN.md`](./docs/MANUAL_TEST_PLAN.md)
- Class-by-class beginner guide: [`docs/ARCHITECTURE_GUIDE.md`](./docs/ARCHITECTURE_GUIDE.md)
- Interview preparation guide: [`docs/INTERVIEW.md`](./docs/INTERVIEW.md)

---

## Future Enhancements
- Optimistic locking (`version` column) for high-concurrency order updates
- Email/webhook notifications on order shipment
- Rate limiting on authentication endpoints
- Flyway schema migrations
