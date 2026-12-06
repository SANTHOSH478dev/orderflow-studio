package com.orderpulse.controller.web;

import com.orderpulse.controller.BaseServlet;
import com.orderpulse.exception.InvalidStatusTransitionException;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.model.Order;
import com.orderpulse.model.OrderStatus;
import com.orderpulse.model.OrderStatusHistory;
import com.orderpulse.model.PagedResult;
import com.orderpulse.model.User;
import com.orderpulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@WebServlet(name = "OrdersServlet", urlPatterns = {"/orders", "/orders/*"})
public class OrdersServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        try {
            if (pathInfo == null || "/".equals(pathInfo)) {
                showOrderList(req, resp);
            } else if ("/create".equals(pathInfo)) {
                req.setAttribute("activeNav", "create-order");
                forwardJsp(req, resp, "create-order.jsp");
            } else if ("/view".equals(pathInfo)) {
                showOrderDetails(req, resp);
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Page not found.");
            }
        } catch (Exception e) {
            handleWebException(req, resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        try {
            if ("/create".equals(pathInfo)) {
                handleCreateOrder(req, resp);
            } else if ("/edit".equals(pathInfo)) {
                handleEditOrder(req, resp);
            } else if ("/status".equals(pathInfo)) {
                handleStatusUpdate(req, resp);
            } else if ("/cancel".equals(pathInfo)) {
                handleCancelOrder(req, resp);
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Action not found.");
            }
        } catch (Exception e) {
            handleWebException(req, resp, e);
        }
    }

    private void showOrderList(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = currentUser(req);

        int page = parseOptionalInt(req.getParameter("page"), 1);
        int size = parseOptionalInt(req.getParameter("size"), 10);

        OrderStatus statusFilter = null;
        String statusParam = req.getParameter("status");
        if (statusParam != null && !statusParam.isBlank()) {
            try {
                statusFilter = OrderStatus.fromString(statusParam);
            } catch (IllegalArgumentException e) {
                throw new ValidationException("Invalid status filter value.");
            }
        }

        Long searchOrderId = null;
        String orderIdParam = req.getParameter("orderId");
        if (orderIdParam != null && !orderIdParam.isBlank()) {
            searchOrderId = ValidationUtil.parsePositiveLong(orderIdParam, "Order ID");
        }

        PagedResult<Order> result = orderService().listOrders(user, statusFilter, searchOrderId, page, size);
        req.setAttribute("pagedResult", result);
        req.setAttribute("selectedStatus", statusParam == null ? "" : statusParam.trim().toUpperCase());
        req.setAttribute("searchOrderId", orderIdParam == null ? "" : orderIdParam.trim());
        req.setAttribute("statuses", OrderStatus.values());
        req.setAttribute("activeNav", "orders");
        forwardJsp(req, resp, "orders.jsp");
    }

    private void showOrderDetails(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long orderId = ValidationUtil.parsePositiveLong(req.getParameter("id"), "Order ID");
        loadOrderDetailsAttributes(req, orderId);
        forwardJsp(req, resp, "order-details.jsp");
    }

    private void handleCreateOrder(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = currentUser(req);
        String customerName = req.getParameter("customerName");
        String productName = req.getParameter("productName");
        String quantityStr = req.getParameter("quantity");
        String totalAmountStr = req.getParameter("totalAmount");

        try {
            int quantity = ValidationUtil.parsePositiveInt(quantityStr, "Quantity");
            BigDecimal totalAmount = ValidationUtil.parseNonNegativeAmount(totalAmountStr, "Total amount");
            Order created = orderService().createOrder(customerName, productName, quantity, totalAmount, user);
            resp.sendRedirect(req.getContextPath() + "/orders/view?id=" + created.getId() + "&msg=created");
        } catch (ValidationException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("customerNameValue", customerName);
            req.setAttribute("productNameValue", productName);
            req.setAttribute("quantityValue", quantityStr);
            req.setAttribute("totalAmountValue", totalAmountStr);
            req.setAttribute("activeNav", "create-order");
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            forwardJsp(req, resp, "create-order.jsp");
        }
    }

    private void handleEditOrder(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = currentUser(req);
        long orderId = ValidationUtil.parsePositiveLong(req.getParameter("id"), "Order ID");
        String customerName = req.getParameter("customerName");
        String productName = req.getParameter("productName");
        String quantityStr = req.getParameter("quantity");
        String totalAmountStr = req.getParameter("totalAmount");

        try {
            int quantity = ValidationUtil.parsePositiveInt(quantityStr, "Quantity");
            BigDecimal totalAmount = ValidationUtil.parseNonNegativeAmount(totalAmountStr, "Total amount");
            orderService().updateOrderDetails(orderId, customerName, productName, quantity, totalAmount, user);
            resp.sendRedirect(req.getContextPath() + "/orders/view?id=" + orderId + "&msg=updated");
        } catch (ValidationException | InvalidStatusTransitionException e) {
            loadOrderDetailsAttributes(req, orderId);
            req.setAttribute("error", e.getMessage());
            resp.setStatus(e instanceof ValidationException ? 400 : 409);
            forwardJsp(req, resp, "order-details.jsp");
        }
    }

    private void handleStatusUpdate(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = currentUser(req);
        long orderId = ValidationUtil.parsePositiveLong(req.getParameter("id"), "Order ID");
        String statusStr = req.getParameter("status");

        try {
            OrderStatus targetStatus;
            try {
                targetStatus = OrderStatus.fromString(statusStr);
            } catch (IllegalArgumentException e) {
                throw new ValidationException("Invalid status value.");
            }
            orderService().updateOrderStatus(orderId, targetStatus, user);
            resp.sendRedirect(req.getContextPath() + "/orders/view?id=" + orderId + "&msg=statusUpdated");
        } catch (ValidationException | InvalidStatusTransitionException e) {
            loadOrderDetailsAttributes(req, orderId);
            req.setAttribute("error", e.getMessage());
            resp.setStatus(e instanceof ValidationException ? 400 : 409);
            forwardJsp(req, resp, "order-details.jsp");
        }
    }

    private void handleCancelOrder(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = currentUser(req);
        long orderId = ValidationUtil.parsePositiveLong(req.getParameter("id"), "Order ID");

        try {
            orderService().cancelOrder(orderId, user);
            resp.sendRedirect(req.getContextPath() + "/orders/view?id=" + orderId + "&msg=cancelled");
        } catch (InvalidStatusTransitionException e) {
            loadOrderDetailsAttributes(req, orderId);
            req.setAttribute("error", e.getMessage());
            resp.setStatus(HttpServletResponse.SC_CONFLICT);
            forwardJsp(req, resp, "order-details.jsp");
        }
    }

    private void loadOrderDetailsAttributes(HttpServletRequest req, long orderId) {
        User user = currentUser(req);
        Order order = orderService().getOrder(orderId, user);
        List<OrderStatusHistory> history = orderService().getOrderHistory(orderId, user);
        req.setAttribute("order", order);
        req.setAttribute("history", history);
        req.setAttribute("allowedNextStatuses", order.getStatus().allowedNextStatuses());
        req.setAttribute("activeNav", "orders");
    }

    private int parseOptionalInt(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Pagination parameter must be a number.");
        }
    }
}
