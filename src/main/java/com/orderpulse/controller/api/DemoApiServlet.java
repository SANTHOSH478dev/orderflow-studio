package com.orderpulse.controller.api;

import com.orderpulse.controller.BaseServlet;
import com.orderpulse.exception.DatabaseUnavailableException;
import com.orderpulse.exception.ForbiddenException;
import com.orderpulse.model.Order;
import com.orderpulse.model.User;
import com.orderpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Protected Azure Monitor demonstration endpoints.
 * Disabled unless DEMO_MODE=true is set AND caller is an authenticated ADMIN.
 *
 * Scenarios:
 *   POST /api/demo/order-success
 *   POST /api/demo/order-validation-error
 *   GET  /api/demo/invalid-order
 *   GET  /api/demo/exception
 *   GET  /api/demo/slow?delayMs=2500
 *   GET  /api/demo/db-failure
 */
@WebServlet(name = "DemoApiServlet", urlPatterns = {"/api/demo/*"})
public class DemoApiServlet extends BaseServlet {

    private static final Logger log = LoggerFactory.getLogger(DemoApiServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            User admin = requireDemoAdmin(req);
            String pathInfo = req.getPathInfo();

            if ("/invalid-order".equals(pathInfo)) {
                orderService().getOrder(99999999L, admin);
            } else if ("/exception".equals(pathInfo)) {
                log.error("Triggering simulated application exception for Azure Monitor demo");
                throw new IllegalStateException("Simulated unexpected runtime failure for Application Insights demo");
            } else if ("/slow".equals(pathInfo)) {
                int delayMs = parseDelay(req.getParameter("delayMs"));
                log.warn("Simulating slow request delayMs={} for Application Insights Performance demo", delayMs);
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("scenario", "slow-request");
                body.put("simulatedDelayMs", delayMs);
                body.put("message", "Slow request completed.");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, body);
            } else if ("/db-failure".equals(pathInfo)) {
                log.error("Triggering simulated database unavailability for Azure Monitor demo");
                throw new DatabaseUnavailableException(
                        "Simulated database connection failure for monitoring demo.",
                        new SQLException("Simulated connection timeout", "08001"));
            } else {
                JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Unknown demo GET scenario.");
            }
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            User admin = requireDemoAdmin(req);
            String pathInfo = req.getPathInfo();

            if ("/order-success".equals(pathInfo)) {
                Order created = orderService().createOrder(
                        "Azure Monitor Demo Customer",
                        "Telemetry Probe Kit",
                        2,
                        new BigDecimal("199.98"),
                        admin
                );
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("scenario", "order-success");
                body.put("order", created);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, body);
            } else if ("/order-validation-error".equals(pathInfo)) {
                // Deliberately invalid quantity=0 to trigger ValidationException + InvalidOrderRequest event
                orderService().createOrder("Demo Validation Test", "Sensor Unit", 0, new BigDecimal("-10.00"), admin);
            } else {
                JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Unknown demo POST scenario.");
            }
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    private User requireDemoAdmin(HttpServletRequest req) {
        if (!isDemoMode()) {
            throw new ForbiddenException("Demo endpoints are disabled. Set DEMO_MODE=true to enable.");
        }
        User user = currentUser(req);
        if (user == null || !user.isAdmin()) {
            throw new ForbiddenException("Administrator role is required to run monitoring demo scenarios.");
        }
        return user;
    }

    private int parseDelay(String raw) {
        if (raw == null || raw.isBlank()) {
            return 2500;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return Math.max(500, Math.min(val, 10000));
        } catch (NumberFormatException e) {
            return 2500;
        }
    }
}
