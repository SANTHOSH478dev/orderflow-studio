# OrderPulse Beginner-Friendly Architecture & Code Guide

This guide explains **every major class and configuration file** in plain language so you can walk through the entire codebase confidently in an interview.

---

## 1. Configuration Files

| File | Purpose (Plain English) |
|---|---|
| `pom.xml` | Maven build file. Declares Java 17, WAR packaging, Servlet 6 / JSTL 3.0, HikariCP, MySQL 8 driver, BCrypt, Jackson, SLF4J/Logback, OpenTelemetry API, JUnit 5, Mockito, and H2 (for offline DAO tests). |
| `src/main/webapp/WEB-INF/web.xml` | Deployment descriptor for Tomcat. Configures 30-minute `HttpOnly` cookie sessions, sets the exact **filter order** (`CorrelationIdFilter` -> `SecurityHeadersFilter` -> `AuthenticationFilter` -> `CsrfFilter`), and maps HTTP 400/403/404/409/500/503 to safe custom JSP error pages. |
| `src/main/webapp/META-INF/context.xml` | Tomcat-specific context config that adds `SameSite=Lax` to the `JSESSIONID` cookie to defend against CSRF. |
| `src/main/resources/logback.xml` | Configures console logging format including `[corrId=%X{correlationId}]` so every log line in a single request shares one correlation ID. |
| `azure/applicationinsights.json` | Configures the Azure Monitor OpenTelemetry Java Agent (`OrderPulse` cloud role name, INFO log capture, JDBC SQL dependency tracking). |
| `azure/setenv.sh` & `setenv.bat` | Tomcat startup hooks that attach `-javaagent:applicationinsights-agent-3.7.10.jar` when `APPLICATIONINSIGHTS_CONNECTION_STRING` is provided. |
| `database/schema.sql` | Creates `orderpulse_db`, `users`, `orders`, and `order_status_history` with foreign keys, `CHECK`/`ENUM` constraints, and indexes. |

---

## 2. Startup & Utilities (`config` & `util`)

- **`AppContextListener`** (`config`): Runs once when Tomcat starts the WAR. It creates a single `HikariDataSource`, DAOs, `TelemetryService`, `AuthService`, and `OrderService`, and stores them in `ServletContext`. When Tomcat stops, it closes the connection pool cleanly.
- **`DataSourceFactory`** (`util`): Reads `DB_URL` (or `DB_HOST`, `DB_PORT`, `DB_NAME`), `DB_USER`, and `DB_PASSWORD` from environment variables to build the HikariCP connection pool. Also provides `isHealthy()` for `/health`.
- **`PasswordUtil`** (`util`): Wraps `at.favre.lib:bcrypt` (cost 12) so plaintext passwords are never stored or compared directly.
- **`ValidationUtil`** (`util`): Server-side checks for non-blank strings, email regex, password length, positive integers, and `BigDecimal` money with max 2 decimal places.
- **`CsrfTokenUtil`** (`util`): Generates a 256-bit `SecureRandom` CSRF token per session and validates it using constant-time comparison (`MessageDigest.isEqual`).
- **`JsonUtil`** (`util`): Shared Jackson `ObjectMapper` (with `JavaTimeModule` for ISO dates) plus `writeError(resp, status, message)` to guarantee consistent `{"error": "...", "status": ...}` JSON errors.

---

## 3. Models & Exceptions (`model` & `exception`)

- **`Role`**: `USER` and `ADMIN`.
- **`OrderStatus`**: Enum holding `CREATED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED` and an `EnumMap` defining the exact allowed transitions (`canTransitionTo`).
- **`User`, `Order`, `OrderStatusHistory`, `DashboardSummary`, `PagedResult`**: Plain Java objects (POJOs). `User.passwordHash` is annotated with `@JsonIgnore` so it can never accidentally leak in JSON responses. `Order.totalAmount` uses `BigDecimal` to avoid floating-point rounding bugs.
- **`AppException` & subclasses**: `ValidationException` (400), `ForbiddenException` (403), `ResourceNotFoundException` (404), `InvalidStatusTransitionException` (409), and `DatabaseUnavailableException` (503).

---

## 4. Data Access Layer (`dao`)

- **`UserDao` & `OrderDao` (Interfaces)**: Define the database contract without tying services to JDBC—this lets Mockito mock the DAOs in unit tests!
- **`JdbcUserDao` & `JdbcOrderDao`**: Execute SQL exclusively with `PreparedStatement` (`?` placeholders) to prevent SQL injection.
  - `createWithHistory` and `updateStatusWithHistory` use manual **JDBC transactions** (`conn.setAutoCommit(false)`, `conn.commit()`, `conn.rollback()` on error) so `orders` and `order_status_history` never get out of sync.
- **`JdbcHelper`**: Translates SQL connection errors (`SQLState 08*`) into `DatabaseUnavailableException` (HTTP 503) and safely rolls back failed transactions.

---

## 5. Business Logic Layer (`service`)

- **`AuthService`**: Validates registration input, checks duplicate emails, hashes passwords with BCrypt, assigns `Role.USER`, and authenticates logins (emitting `LoginFailed` telemetry on failure).
- **`OrderService`**: Enforces all business rules—input validation, ownership checks (`USER` owns only their orders; `ADMIN` sees all), edit lock after shipping, role checks on fulfillment advancement, and the `OrderStatus` state machine (logging `"Invalid status update"` + emitting `InvalidStatusTransition` on disallowed moves).
- **`TelemetryService`**: Emits custom business events (`OrderCreated`, `OrderUpdated`, `OrderCancelled`, `InvalidOrderRequest`, `InvalidStatusTransition`, `LoginFailed`) to SLF4J and the OpenTelemetry Logs Bridge (`microsoft.custom_event.name` -> Azure Application Insights `customEvents`), with zero PII.

---

## 6. Filters & Controllers (`filter` & `controller`)

- **`CorrelationIdFilter`**: Adds a unique `X-Correlation-ID` to SLF4J MDC and response headers, and logs request duration.
- **`SecurityHeadersFilter`**: Sets `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Content-Security-Policy`, and `Cache-Control: no-store`.
- **`AuthenticationFilter`**: Protects all non-public routes; redirects unauthenticated browsers to `/login` and returns JSON `401` for `/api/*`.
- **`CsrfFilter`**: Enforces CSRF tokens on `POST`, `PUT`, `PATCH`, `DELETE`.
- **Web Servlets** (`HomeServlet`, `LoginServlet`, `RegisterServlet`, `LogoutServlet`, `DashboardServlet`, `OrdersServlet`): Thin controllers that parse parameters, call services, and forward to JSPs (or redirect after POST).
- **API Servlets** (`AuthApiServlet`, `OrderApiServlet`, `DashboardApiServlet`, `HealthServlet`, `DemoApiServlet`): Return JSON responses with proper REST status codes (`200`, `201`, `400`, `401`, `403`, `404`, `409`, `500`, `503`).
