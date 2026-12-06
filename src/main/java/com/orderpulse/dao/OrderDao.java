package com.orderpulse.dao;

import com.orderpulse.model.DashboardSummary;
import com.orderpulse.model.Order;
import com.orderpulse.model.OrderStatus;
import com.orderpulse.model.OrderStatusHistory;
import com.orderpulse.model.PagedResult;

import java.util.List;
import java.util.Optional;

/**
 * Data access contract for orders, status history, and dashboard aggregations.
 * Defined as an interface so OrderService can be unit tested with Mockito.
 */
public interface OrderDao {

    Order createWithHistory(Order order, long createdByUserId);

    Optional<Order> findById(long id);

    PagedResult<Order> findOrders(Long createdByFilter, OrderStatus statusFilter, Long searchOrderId, int page, int size);

    boolean updateDetails(Order order);

    Order updateStatusWithHistory(long orderId, OrderStatus oldStatus, OrderStatus newStatus, long changedByUserId);

    List<OrderStatusHistory> findHistoryByOrderId(long orderId);

    DashboardSummary getDashboardSummary(Long createdByFilter, int recentLimit);
}
