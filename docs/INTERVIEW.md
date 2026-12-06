# OrderPulse – Fresher Interview Preparation Guide

Prepared for roles: **System Engineer Trainee**, **Associate Software Engineer / Java Developer**, **Cloud Support Engineer**, and **Associate Technology / Consulting**.

---

## 1. Project Questions (OrderPulse)

### Q1. Explain OrderPulse in 60 seconds.
**Answer:** OrderPulse is a layered Java 17 web application built with Jakarta Servlet 6, JSP/JSTL, JDBC with HikariCP connection pooling, and MySQL 8—without Spring—to master core web fundamentals. Users can register, log in securely (BCrypt + CSRF + session rotation), create and manage demonstration orders, and track every status change in an audit history table inside a database transaction. It also integrates the Azure Monitor OpenTelemetry Java Agent (`applicationinsights-agent-3.7.10.jar`) to monitor HTTP latency, SQL dependencies, exceptions, and custom business events (`OrderCreated`, `InvalidStatusTransition`), and includes a Docker Compose setup and GitHub Actions CI pipeline.

### Q2. Why did you split the code into `controller`, `service`, `dao`, `model`, `filter`, and `util` layers?
**Answer:** Separation of concerns makes code readable, maintainable, and testable:
- **Servlets (`controller`)** only handle HTTP parsing, calling services, and returning JSPs or JSON.
- **Services (`service`)** enforce business rules (validation, role checks, status transition rules).
- **DAOs (`dao`)** encapsulate SQL (`PreparedStatement`) behind interfaces (`OrderDao`, `UserDao`), which allows us to mock the database with **Mockito** in unit tests without needing a live MySQL instance.

### Q3. Why learn Servlets and JDBC before Spring Boot?
**Answer:** Spring MVC (`DispatcherServlet`) and Spring Data JPA are built on top of Servlets and JDBC. Building OrderPulse with raw Servlets, Filters, and JDBC teaches you what Spring automates behind the scenes: request filtering, session cookies, connection pooling, manual transaction commit/rollback, and exception-to-HTTP mapping.

### Q4. Trace a request from browser to database (e.g., updating order status).
**Answer:**
1. Browser submits `POST /orders/status` with `_csrf` token and `JSESSIONID` cookie.
2. `CorrelationIdFilter` assigns an ID to SLF4J `MDC` and starts timing.
3. `SecurityHeadersFilter` attaches `X-Frame-Options`, `CSP`, `X-Content-Type-Options`, and `Cache-Control`.
4. `AuthenticationFilter` verifies `session.getAttribute("currentUser")` exists.
5. `CsrfFilter` compares the submitted `_csrf` token against the session token in constant time.
6. `OrdersServlet` parses `id` and `status` and calls `OrderService.updateOrderStatus(...)`.
7. `OrderService` checks ownership/ADMIN role and validates `OrderStatus.canTransitionTo(target)`.
8. `JdbcOrderDao.updateStatusWithHistory(...)` borrows a connection from `HikariDataSource`, sets `autoCommit = false`, updates `orders`, inserts into `order_status_history`, and commits (or rolls back on failure).
9. `TelemetryService` emits an `OrderUpdated` OpenTelemetry custom event, and `OrdersServlet` redirects (`PRG` pattern) to `/orders/view`.

### Q5. How do you ensure `orders` and `order_status_history` stay consistent?
**Answer:** Using a **JDBC transaction** (`connection.setAutoCommit(false)`). Both `UPDATE orders` and `INSERT INTO order_status_history` run on the same `Connection`. If either statement fails or affects 0 rows (e.g., concurrent status update), we call `connection.rollback()`, ensuring we never have a status change without an audit trail.

### Q6. What is connection pooling and why use HikariCP?
**Answer:** Opening a TCP + MySQL handshake per HTTP request is slow (~50–200ms). **HikariCP** keeps a pool of pre-opened database connections (`minimumIdle=2`, `maximumPoolSize=10`) in memory, lends a connection for milliseconds, and returns it on `conn.close()`.

### Q7. How did you secure OrderPulse?
**Answer:**
- **SQL Injection:** `PreparedStatement` with `?` placeholders everywhere.
- **Passwords:** BCrypt (`at.favre.lib:bcrypt`, cost 12) with automatic per-user random salt.
- **Session Fixation & Cookie Security:** `session.invalidate()` + `request.changeSessionId()` on login, `HttpOnly`, `SameSite=Lax`, 30-min timeout.
- **CSRF:** Per-session `SecureRandom` token checked with `MessageDigest.isEqual` on all `POST/PUT/PATCH/DELETE` requests.
- **XSS:** `<c:out>` encoding in JSPs + strict `Content-Security-Policy` (no inline scripts).
- **Safe Errors:** Generic messages in `500.jsp`/`503.jsp` and JSON responses; details only in logs.

### Q8. What would you improve next in OrderPulse?
**Answer:** Add optimistic locking (`version` column on `orders`), pagination cursoring for very large tables, a dead-letter/retry queue for notifications, Flyway/Liquibase schema migrations, and rate-limiting on `/login`.

---

## 2. Core Java Questions

1. **OOP Principles:** Encapsulation (private fields + service boundary), Abstraction (`OrderDao` interface), Inheritance (`ValidationException extends AppException`), Polymorphism (`JdbcOrderDao` vs Mockito mock implementing `OrderDao`).
2. **Checked vs Unchecked Exceptions:** Checked exceptions (`SQLException`, `IOException`) force handling at compile time; unchecked (`RuntimeException` like `AppException`) propagate cleanly to a central HTTP error handler without cluttering method signatures.
3. **`equals` and `hashCode`:** If two objects are equal according to `equals()`, they MUST return the same `hashCode()` so `HashMap` and `HashSet` locate them in the right bucket.
4. **Immutability:** An immutable class (e.g., Java `record`, `String`, `BigDecimal`) has `final` fields and no setters—making it thread-safe by design and safe as `Map` keys.
5. **Why `BigDecimal` for money instead of `double`/`float`?** Binary floating-point cannot represent base-10 decimals like `0.1` or `19.99` exactly (`0.1 + 0.2 = 0.30000000000000004`). `BigDecimal` stores exact base-10 digits and supports explicit rounding modes.
6. **Java 8+ features:**
   - **Lambdas & Streams:** Filtering/transforming collections declaratively.
   - **`Optional<T>`:** Used in `UserDao.findByEmail` and `OrderDao.findById` to explicitly signal "may be absent" and prevent `NullPointerException`.
   - **Java 17 `record`:** Used for concise immutable DTOs (`LoginRequest`, `OrderPayload`, `ValidatedOrderInput`).
7. **Collections:** `ArrayList` (O(1) random access), `LinkedHashMap` (insertion-ordered key-value pairs for JSON payloads), `EnumMap` / `EnumSet` (fast bit/array-backed structures used in `OrderStatus.ALLOWED_TRANSITIONS`).
8. **Multithreading basics in Servlets:** Tomcat uses a thread pool where **one Servlet instance handles many concurrent requests**. Therefore, Servlets must never store per-request state in instance fields—only stateless services/DataSource (`ServletContext`) or per-request `HttpServletRequest` / `HttpSession`.

---

## 3. Servlets & Web Questions

1. **Servlet Lifecycle:** `init()` (called once at startup) -> `service()` (called per request on a worker thread, dispatching to `doGet`/`doPost`/etc.) -> `destroy()` (called once on shutdown).
2. **Session vs Cookie:** Cookies are small key-value data stored in the browser; `HttpSession` stores user state on the server and sends only a random `JSESSIONID` cookie to the browser.
3. **Servlet Filter:** Intercepts requests *before* and responses *after* a Servlet (`FilterChain.doFilter`). Ideal for cross-cutting concerns like logging (`CorrelationIdFilter`), security headers, auth, and CSRF.
4. **`doGet` vs `doPost`:** `GET` is idempotent and read-only (parameters in URL); `POST` submits a body to create/mutate state.
5. **Forward vs Redirect (`PRG` pattern):**
   - `forward()` happens internally on the server (same URL, keeps request attributes, used to render JSPs).
   - `sendRedirect()` sends HTTP 302 to the browser (new URL, new GET request)—used after `POST` (**Post-Redirect-Get**) so refreshing the browser doesn't re-submit an order!
6. **Key HTTP Status Codes:** `200 OK`, `201 Created`, `400 Bad Request`, `401 Unauthorized` (not logged in), `403 Forbidden` (logged in, not allowed), `404 Not Found`, `409 Conflict` (invalid state transition), `500 Internal Server Error`, `503 Service Unavailable` (DB down).

---

## 4. JDBC & SQL Questions

1. **`Statement` vs `PreparedStatement`:** `Statement` concatenates strings (vulnerable to SQL injection and re-parsed every time). `PreparedStatement` pre-compiles SQL with `?` placeholders and binds values safely as data, never executable SQL.
2. **Transactions & Isolation:** Atomicity (`commit`/`rollback`), Consistency, Isolation (`READ COMMITTED`, `REPEATABLE READ` default in MySQL InnoDB), Durability.
3. **Joins:** `INNER JOIN` (`orders o JOIN users u ON o.created_by = u.id`) matches rows present in both tables; `LEFT JOIN` keeps all left rows even without a right match.
4. **Indexes:** B-Tree indexes on `orders(status)`, `orders(created_by)`, and `orders(created_at)` turn full table scans into fast O(log N) lookups for filtered/paginated queries.
5. **Normalization:** Separating `users`, `orders`, and `order_status_history` (3NF) avoids duplicating user names/emails on every order and supports unlimited status transitions per order.

---

## 5. Azure Monitor & Cloud Support Questions

1. **What does the Application Insights Java Agent collect automatically?**
   - Incoming HTTP `requests` (URL, status code, duration)
   - Outgoing `dependencies` (MySQL JDBC queries and durations)
   - Unhandled & tracked `exceptions`
   - Logback/SLF4J `traces`
   - JVM performance counters (CPU, heap memory, GC) and **Live Metrics**.
2. **Requests vs Dependencies vs Exceptions:** A `request` is an incoming HTTP call to Tomcat; a `dependency` is an outgoing call made by your app (like a MySQL query); an `exception` is a Java error thrown during execution. All share the same `operation_Id` for end-to-end tracing.
3. **How do you emit custom business events in Application Insights Java 3.x?**
   - Via the OpenTelemetry Logs Bridge (`GlobalOpenTelemetry.get().getLogsBridge()`) with the `microsoft.custom_event.name` attribute, which maps into the `customEvents` table in Log Analytics.
4. **How would you investigate a 500 or 503 spike in production?**
   - Open **Application Insights -> Failures**, filter by time window and status code (`500` or `503`), click a failing operation, inspect the **End-to-end transaction** view (linking request -> failed SQL dependency -> exception stack trace), and run KQL on `exceptions` and `traces` filtered by `operation_Id` or correlation ID.
5. **How do alerts work?**
   - An Azure Monitor Alert Rule periodically runs a KQL query (e.g. `requests | where toint(resultCode) >= 500` every 1 min over a 5-min window), evaluates a threshold (`> 5`), and triggers an **Action Group** (email/Teams/webhook).

---

## 6. Spring Boot Comparison (Phase 1 vs Phase 2 `orderpulse-spring`)

| Concern | Phase 1 (Servlets + JDBC) | Phase 2 (`orderpulse-spring`) |
|---|---|---|
| HTTP Routing | `HttpServlet` subclasses + `web.xml` | `@RestController` + `@GetMapping`/`@PostMapping` |
| Dependency Wiring | Manual construction in `AppContextListener` | `@Service`, `@Repository`, constructor Injection (IoC) |
| Database Access | `JdbcOrderDao` + `PreparedStatement` + manual `commit()`/`rollback()` | `Spring Data JPA` (`JpaRepository`) + `@Transactional` |
| Config & Pool | `DataSourceFactory` + env vars | `application.yml` + Spring Boot auto-configuration (still uses HikariCP!) |
| Error Handling | `BaseServlet.handleApiException` + `web.xml` `<error-page>` | `@RestControllerAdvice` (`@ExceptionHandler`) |

---

## 7. Behavioural Questions (Using OrderPulse)

- **"Tell me about a challenging bug you solved."**
  Talk about preventing concurrent or invalid order status updates: implementing `UPDATE orders SET status = ? WHERE id = ? AND status = ?` inside a JDBC transaction so two admins clicking at the same time cannot overwrite status or break `order_status_history`, and testing all 25 status pairs in `OrderStatusTest`.
- **"How do you ensure code quality and security?"**
  Explain writing DAO interfaces for Mockito testing, enforcing `PreparedStatement`, BCrypt, CSRF tokens, `<c:out>` XSS encoding, and setting up GitHub Actions CI (`mvn clean verify` against MySQL 8) so regressions are caught automatically.

---

## 8. Coding Practice List (Easy to Medium)

1. **Arrays:** Two Sum, Best Time to Buy and Sell Stock, Move Zeroes, Maximum Subarray (Kadane's).
2. **Strings:** Valid Palindrome, Valid Anagram, Longest Common Prefix, First Unique Character in a String.
3. **Hash Maps:** Group Anagrams, Top K Frequent Elements, Subarray Sum Equals K, Contains Duplicate.
4. **Sorting & Searching:** Binary Search, Search Insert Position, Merge Intervals, Kth Largest Element.
5. **Stacks / Queues / OOP:** Valid Parentheses, Implement Queue using Stacks, Design an Order Status State Machine (exactly like `OrderStatus.java`!).
