package com.orderpulse.controller.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.orderpulse.controller.BaseServlet;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.model.Order;
import com.orderpulse.model.OrderStatus;
import com.orderpulse.model.OrderStatusHistory;
import com.orderpulse.model.PagedResult;
import com.orderpulse.model.User;
import com.orderpulse.util.JsonUtil;
import com.orderpulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST-style JSON endpoints for Orders:
 *   GET    /api/orders?page=1&size=10&status=CREATED
 *   GET    /api/orders/{id}
 *   POST   /api/orders
 *   PUT    /api/orders/{id}
 *   PATCH  /api/orders/{id}/status
 *   DELETE /api/orders/{id}  (cancels the order)
 */
@WebServlet(name = "OrderApiServlet", urlPatterns = {"/api/orders", "/api/orders/*"})
public class OrderApiServlet extends BaseServlet {

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(req.getMethod())) {
            doPatch(req, resp);
            return;
        }
        super.service(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            User user = currentUser(req);
            String pathInfo = req.getPathInfo();

            if (pathInfo == null || "/".equals(pathInfo)) {
                int page = parseOptionalInt(req.getParameter("page"), 1);
                int size = parseOptionalInt(req.getParameter("size"), 10);

                OrderStatus statusFilter = null;
                String statusParam = req.getParameter("status");
                if (statusParam != null && !statusParam.isBlank()) {
                    try {
                        statusFilter = OrderStatus.fromString(statusParam);
                    } catch (IllegalArgumentException e) {
                        throw new ValidationException("Invalid status filter.");
                    }
                }

                Long searchOrderId = null;
                String orderIdParam = req.getParameter("orderId");
                if (orderIdParam != null && !orderIdParam.isBlank()) {
                    searchOrderId = ValidationUtil.parsePositiveLong(orderIdParam, "orderId");
                }

                PagedResult<Order> paged = orderService().listOrders(user, statusFilter, searchOrderId, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, paged);
            } else {
                long orderId = parseSingleIdSegment(pathInfo);
                Order order = orderService().getOrder(orderId, user);
                List<OrderStatusHistory> history = orderService().getOrderHistory(orderId, user);

                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("order", order);
                payload.put("history", history);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, payload);
            }
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String pathInfo = req.getPathInfo();
            if (pathInfo != null && !"/".equals(pathInfo)) {
                JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
                return;
            }
            OrderPayload payload = readOrderPayload(req);
            Order created = orderService().createOrder(
                    payload.customerName(),
                    payload.productName(),
                    payload.quantity(),
                    payload.totalAmount(),
                    currentUser(req)
            );
            JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, created);
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            long orderId = parseSingleIdSegment(req.getPathInfo());
            OrderPayload payload = readOrderPayload(req);
            Order updated = orderService().updateOrderDetails(
                    orderId,
                    payload.customerName(),
                    payload.productName(),
                    payload.quantity(),
                    payload.totalAmount(),
                    currentUser(req)
            );
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, updated);
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    protected void doPatch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String pathInfo = req.getPathInfo();
            if (pathInfo == null || !pathInfo.matches("^/\\d+/status$")) {
                JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Expected /api/orders/{id}/status.");
                return;
            }
            String[] parts = pathInfo.split("/");
            long orderId = ValidationUtil.parsePositiveLong(parts[1], "orderId");

            StatusPayload payload;
            try {
                payload = JsonUtil.readBody(req, StatusPayload.class);
            } catch (JsonProcessingException e) {
                throw new ValidationException("Invalid JSON request body.");
            }
            if (payload == null || payload.status() == null || payload.status().isBlank()) {
                throw new ValidationException("Field 'status' is required.");
            }

            OrderStatus targetStatus;
            try {
                targetStatus = OrderStatus.fromString(payload.status());
            } catch (IllegalArgumentException e) {
                throw new ValidationException("Unknown order status: " + payload.status());
            }

            Order updated = orderService().updateOrderStatus(orderId, targetStatus, currentUser(req));
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, updated);
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            long orderId = parseSingleIdSegment(req.getPathInfo());
            Order cancelled = orderService().cancelOrder(orderId, currentUser(req));
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("message", "Order cancelled.");
            body.put("order", cancelled);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, body);
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    private OrderPayload readOrderPayload(HttpServletRequest req) throws IOException {
        try {
            OrderPayload payload = JsonUtil.readBody(req, OrderPayload.class);
            if (payload == null || payload.quantity() == null || payload.totalAmount() == null) {
                throw new ValidationException("customerName, productName, quantity, and totalAmount are required.");
            }
            return payload;
        } catch (JsonProcessingException e) {
            throw new ValidationException("Invalid JSON request body.");
        }
    }

    private long parseSingleIdSegment(String pathInfo) {
        if (pathInfo == null || pathInfo.equals("/")) {
            throw new ValidationException("Order ID is required in the URL path.");
        }
        String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        if (trimmed.contains("/")) {
            throw new ValidationException("Invalid order URL path.");
        }
        return ValidationUtil.parsePositiveLong(trimmed, "orderId");
    }

    private int parseOptionalInt(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Pagination parameter must be an integer.");
        }
    }

    private record OrderPayload(String customerName, String productName, Integer quantity, BigDecimal totalAmount) {
    }

    private record StatusPayload(String status) {
    }
}
