# Azure Monitor & Application Insights: Demo Guide, KQL Queries, and Alert Rule

> **Note:** Azure integration in this repository is **configured but untested** until you supply your own `APPLICATIONINSIGHTS_CONNECTION_STRING` from an active Azure Application Insights resource.

---

## 1. Demo Scenarios and Where They Appear in Application Insights

Start the app with `DEMO_MODE=true` and `APPLICATIONINSIGHTS_CONNECTION_STRING` configured, sign in as an `ADMIN` (`admin@orderpulse.demo`), and trigger the 6 scenarios from the Dashboard demo panel or `scripts/run-azure-demo.ps1` / `scripts/run-azure-demo.sh`.

| # | Scenario | Endpoint | Expected HTTP | Where to Inspect in Azure Portal |
|---|---|---|---|---|
| 1 | Successful order creation | `POST /api/demo/order-success` | `201 Created` | **Transaction search / Logs**: `requests` (201), `dependencies` (SQL `INSERT INTO orders`, `INSERT INTO order_status_history`), `customEvents` (`OrderCreated`), `traces` (`Order created`) |
| 2 | Failed order creation (validation) | `POST /api/demo/order-validation-error` | `400 Bad Request` | **Failures** (Response code 400), `customEvents` (`InvalidOrderRequest`), `traces` (WARN log) |
| 3 | Invalid order ID | `GET /api/demo/invalid-order` | `404 Not Found` | **Failures** (Response code 404), `dependencies` (`SELECT ... WHERE o.id = ?` returning 0 rows) |
| 4 | Simulated application exception | `GET /api/demo/exception` | `500 Internal Server Error` | **Failures -> Exceptions**: `IllegalStateException`, stack trace, correlation ID linking `requests`, `exceptions`, and `traces` |
| 5 | Slow request simulation | `GET /api/demo/slow?delayMs=2500` | `200 OK` (~2.5s) | **Performance**: `GET /api/demo/slow` appears in top slow operations with P95/P99 latency spike; **Live Metrics** shows real-time duration |
| 6 | Database connection failure simulation | `GET /api/demo/db-failure` | `503 Service Unavailable` | **Failures -> Response codes (503)**, `exceptions` (`DatabaseUnavailableException` / `SQLException` SQLState `08001`), **Live Metrics** error rate spike |

---

## 2. Kusto Query Language (KQL) Queries

Run these in **Application Insights -> Monitoring -> Logs**.

### 2.1 Failed Requests (4xx / 5xx)
```kusto
requests
| where timestamp > ago(24h)
| where success == false or toint(resultCode) >= 400
| project timestamp, name, url, resultCode, duration, operation_Id
| order by timestamp desc
```

### 2.2 Java Exceptions
```kusto
exceptions
| where timestamp > ago(24h)
| project timestamp, type, outerMessage, innermostMessage, operation_Name, operation_Id
| order by timestamp desc
```

### 2.3 Slow Requests (Percentile Durations)
```kusto
requests
| where timestamp > ago(24h)
| summarize
    requestCount = count(),
    avgMs = avg(duration),
    p50Ms = percentile(duration, 50),
    p95Ms = percentile(duration, 95),
    p99Ms = percentile(duration, 99)
    by operation_Name
| order by p95Ms desc
```

### 2.4 Request Volume Over Time
```kusto
requests
| where timestamp > ago(24h)
| summarize totalRequests = count(), failedRequests = countif(success == false) by bin(timestamp, 5m)
| render timechart
```

### 2.5 Custom Order Business Events (`customEvents`)
Emitted by `TelemetryService` using OpenTelemetry Logs Bridge (`microsoft.custom_event.name`).
```kusto
customEvents
| where timestamp > ago(24h)
| where name in ("OrderCreated", "OrderUpdated", "OrderCancelled", "InvalidOrderRequest", "InvalidStatusTransition", "LoginFailed")
| project timestamp, name, customDimensions, operation_Id
| order by timestamp desc
```

### 2.6 Top Failing Operations
```kusto
requests
| where timestamp > ago(24h)
| where success == false
| summarize failureCount = count(), sampleCodes = make_set(resultCode) by operation_Name
| top 10 by failureCount desc
```

---

## 3. Azure Monitor Alert Rule Example (Failed Requests)

This rule notifies your team automatically whenever OrderPulse experiences an elevated rate of failed HTTP requests (for example, 5xx errors during a database outage).

- **Scope:** Your Application Insights resource (`orderpulse-ai`)
- **Signal type:** Log Analytics / Custom Log Search (or Metric: `Failed requests`)
- **Condition (Log Search Alert):**
  ```kusto
  requests
  | where toint(resultCode) >= 500
  ```
  - **Measure:** Table rows (`Count`)
  - **Aggregation granularity (Period):** `5 minutes`
  - **Frequency of evaluation:** `1 minute`
  - **Operator & Threshold:** `Greater than 5` (triggers if more than 5 HTTP 5xx requests occur within 5 minutes)
- **Severity:** `Sev 2 - Warning` (or `Sev 1 - Error` for production)
- **Action Group:** `orderpulse-oncall-ag`
  - **Notification type:** Email / SMS / Microsoft Teams / Webhook to on-call engineer
- **What it does:** Every minute, Azure Monitor checks the last 5 minutes of `requests` telemetry. If 5xx failures exceed 5, the alert fires (`Fired`), sends an email/notification with the query link and operation details, and automatically resolves (`Resolved`) once failures drop back below threshold.
