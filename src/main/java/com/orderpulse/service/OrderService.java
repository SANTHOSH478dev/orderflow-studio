package com.orderpulse.service;

import com.orderpulse.dao.OrderDao;
import com.orderpulse.exception.ForbiddenException;
import com.orderpulse.exception.InvalidStatusTransitionException;
import com.orderpulse.exception.ResourceNotFoundException;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.model.DashboardSummary;
import com.orderpulse.model.Order;
import com.orderpulse.model.OrderStatus;
import com.orderpulse.model.OrderStatusHistory;
import com.orderpulse.model.PagedResult;
import com.orderpulse.model.User;
import com.orderpulse.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;

/**
 * Business logic for Order management, role-based access control (USER vs ADMIN),
 * validation, and the order status transition state machine.
 */
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int DASHBOARD_RECENT_LIMIT = 5;

    private final OrderDao orderDao;
    private final TelemetryService telemetryService;

    public OrderService(OrderDao orderDao, TelemetryService telemetryService) {
        this.orderDao = orderDao;
        this.telemetryService = telemetryService;
    }

    public Order createOrder(String customerName, String productName, int quantity,
                             BigDecimal totalAmount, User currentUser) {
        requireAuthenticated(currentUser);
        ValidatedOrderInput input = validateOrderInput(customerName, productName, quantity, totalAmount);

        Order order = new Order();
        order.setCustomerName(input.customerName());
        order.setProductName(input.productName());
        order.setQuantity(input.quantity());
        order.setTotalAmount(input.totalAmount());
        order.setStatus(OrderStatus.CREATED);
        order.setCreatedBy(currentUser.getId());

        Order created = orderDao.createWithHistory(order, currentUser.getId());
        log.info("Order created: orderId={}, byUser={}", created.getId(), currentUser.getId());
        telemetryService.trackOrderCreated(created.getId(), created.getQuantity());
        return created;
    }

    public Order getOrder(long orderId, User currentUser) {
        requireAuthenticated(currentUser);
        Order order = orderDao.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID " + orderId));
        enforceOwnershipOrAdmin(order, currentUser);
        return order;
    }

    public List<OrderStatusHistory> getOrderHistory(long orderId, User currentUser) {
        getOrder(orderId, currentUser);
        return orderDao.findHistoryByOrderId(orderId);
    }

    public PagedResult<Order> listOrders(User currentUser, OrderStatus statusFilter,
                                         Long searchOrderId, int page, int size) {
        requireAuthenticated(currentUser);
        int safePage = Math.max(1, page);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        Long createdByFilter = currentUser.isAdmin() ? null : currentUser.getId();
        return orderDao.findOrders(createdByFilter, statusFilter, searchOrderId, safePage, safeSize);
    }

    public Order updateOrderDetails(long orderId, String customerName, String productName,
                                    int quantity, BigDecimal totalAmount, User currentUser) {
        Order existing = getOrder(orderId, currentUser);

        if (existing.getStatus() != OrderStatus.CREATED && existing.getStatus() != OrderStatus.PROCESSING) {
            telemetryService.trackInvalidOrderRequest("EDIT_LOCKED_STATUS");
            throw new InvalidStatusTransitionException(
                    "Order details can only be edited when status is CREATED or PROCESSING.");
        }

        ValidatedOrderInput input = validateOrderInput(customerName, productName, quantity, totalAmount);
        existing.setCustomerName(input.customerName());
        existing.setProductName(input.productName());
        existing.setQuantity(input.quantity());
        existing.setTotalAmount(input.totalAmount());

        orderDao.updateDetails(existing);
        Order updated = orderDao.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID " + orderId));
        log.info("Order details updated: orderId={}, byUser={}", orderId, currentUser.getId());
        telemetryService.trackOrderUpdated(orderId, "DETAILS", updated.getStatus());
        return updated;
    }

    public Order updateOrderStatus(long orderId, OrderStatus targetStatus, User currentUser) {
        Order existing = getOrder(orderId, currentUser);

        if (targetStatus == null) {
            telemetryService.trackInvalidOrderRequest("MISSING_TARGET_STATUS");
            throw new ValidationException("Target order status is required.");
        }

        // Standard USER can only cancel their own order; only ADMIN can advance fulfillment
        if (!currentUser.isAdmin() && targetStatus != OrderStatus.CANCELLED) {
            throw new ForbiddenException("Only administrators can move orders to " + targetStatus + ".");
        }

        OrderStatus currentStatus = existing.getStatus();
        if (!currentStatus.canTransitionTo(targetStatus)) {
            telemetryService.trackInvalidStatusTransition(orderId, currentStatus, targetStatus);
            throw new InvalidStatusTransitionException(
                    String.format("Invalid status transition from %s to %s.", currentStatus, targetStatus));
        }

        Order updated = orderDao.updateStatusWithHistory(orderId, currentStatus, targetStatus, currentUser.getId());
        log.info("Order status updated: orderId={}, {} -> {}, byUser={}",
                orderId, currentStatus, targetStatus, currentUser.getId());

        if (targetStatus == OrderStatus.CANCELLED) {
            telemetryService.trackOrderCancelled(orderId, currentStatus);
        } else {
            telemetryService.trackOrderUpdated(orderId, "STATUS", targetStatus);
        }
        return updated;
    }

    public Order cancelOrder(long orderId, User currentUser) {
        return updateOrderStatus(orderId, OrderStatus.CANCELLED, currentUser);
    }

    public DashboardSummary getDashboardSummary(User currentUser) {
        requireAuthenticated(currentUser);
        Long createdByFilter = currentUser.isAdmin() ? null : currentUser.getId();
        return orderDao.getDashboardSummary(createdByFilter, DASHBOARD_RECENT_LIMIT);
    }

    private ValidatedOrderInput validateOrderInput(String customerName, String productName,
                                                   int quantity, BigDecimal totalAmount) {
        try {
            String validCustomer = ValidationUtil.requireNonBlank(customerName, "Customer name", 120);
            String validProduct = ValidationUtil.requireNonBlank(productName, "Product name", 150);
            if (quantity <= 0) {
                throw new ValidationException("Quantity must be greater than zero.");
            }
            if (quantity > 100000) {
                throw new ValidationException("Quantity must not exceed 100,000.");
            }
            if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException("Total amount must be zero or greater.");
            }
            if (totalAmount.scale() > 2) {
                throw new ValidationException("Total amount can have at most 2 decimal places.");
            }
            return new ValidatedOrderInput(validCustomer, validProduct, quantity, totalAmount);
        } catch (ValidationException e) {
            telemetryService.trackInvalidOrderRequest("VALIDATION_ERROR");
            throw e;
        }
    }

    private void requireAuthenticated(User currentUser) {
        if (currentUser == null) {
            throw new ForbiddenException("Authentication is required.");
        }
    }

    private void enforceOwnershipOrAdmin(Order order, User currentUser) {
        if (!currentUser.isAdmin() && order.getCreatedBy() != currentUser.getId()) {
            log.warn("Forbidden order access attempt: orderId={}, userId={}", order.getId(), currentUser.getId());
            throw new ForbiddenException("You do not have permission to access this order.");
        }
    }

    private record ValidatedOrderInput(String customerName, String productName, int quantity, BigDecimal totalAmount) {
    }
}
