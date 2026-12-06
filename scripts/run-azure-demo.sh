#!/usr/bin/env bash
set -euo pipefail

# Triggers all 6 Azure Monitor demo scenarios against OrderPulse (requires DEMO_MODE=true)
BASE_URL="${BASE_URL:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@orderpulse.demo}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-Admin@123}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

echo "1) Signing in as $ADMIN_EMAIL..."
LOGIN_RESP=$(curl -s -c "$COOKIE_JAR" -X POST "$BASE_URL/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}")

CSRF_TOKEN=$(echo "$LOGIN_RESP" | sed -n 's/.*"csrfToken":"\([^"]*\)".*/\1/p')
if [ -z "$CSRF_TOKEN" ]; then
  echo "Login failed: $LOGIN_RESP"
  exit 1
fi

echo "2) Scenario 1 - Successful order creation (201)"
curl -s -b "$COOKIE_JAR" -w "\nHTTP %{http_code}\n" -X POST "$BASE_URL/api/demo/order-success" -H "X-CSRF-Token: $CSRF_TOKEN"

echo "3) Scenario 2 - Validation error (400)"
curl -s -b "$COOKIE_JAR" -w "\nHTTP %{http_code}\n" -X POST "$BASE_URL/api/demo/order-validation-error" -H "X-CSRF-Token: $CSRF_TOKEN"

echo "4) Scenario 3 - Invalid order ID (404)"
curl -s -b "$COOKIE_JAR" -w "\nHTTP %{http_code}\n" "$BASE_URL/api/demo/invalid-order"

echo "5) Scenario 4 - Simulated application exception (500)"
curl -s -b "$COOKIE_JAR" -w "\nHTTP %{http_code}\n" "$BASE_URL/api/demo/exception"

echo "6) Scenario 5 - Slow request (2500ms)"
curl -s -b "$COOKIE_JAR" -w "\nHTTP %{http_code}\n" "$BASE_URL/api/demo/slow?delayMs=2500"

echo "7) Scenario 6 - Database failure simulation (503)"
curl -s -b "$COOKIE_JAR" -w "\nHTTP %{http_code}\n" "$BASE_URL/api/demo/db-failure"
