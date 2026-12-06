package com.orderpulse.controller.api;

import com.orderpulse.controller.BaseServlet;
import com.orderpulse.util.DataSourceFactory;
import com.orderpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check endpoint for Docker, load balancers, and Azure App Service.
 * Returns 200 UP when database connectivity is healthy, or 503 DOWN when unreachable.
 */
@WebServlet(name = "HealthServlet", urlPatterns = {"/health"})
public class HealthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean dbHealthy = DataSourceFactory.isHealthy(dataSource());
        int status = dbHealthy ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", dbHealthy ? "UP" : "DOWN");
        body.put("database", dbHealthy ? "UP" : "DOWN");
        body.put("demoMode", isDemoMode());
        body.put("timestamp", Instant.now().toString());
        JsonUtil.writeJson(resp, status, body);
    }
}
