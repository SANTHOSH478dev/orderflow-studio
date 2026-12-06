package com.orderpulse.dao;

import com.orderpulse.exception.InvalidStatusTransitionException;
import com.orderpulse.exception.ResourceNotFoundException;
import com.orderpulse.model.DashboardSummary;
import com.orderpulse.model.Order;
import com.orderpulse.model.OrderStatus;
import com.orderpulse.model.OrderStatusHistory;
import com.orderpulse.model.PagedResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of OrderDao.
 * Uses PreparedStatement for all queries and explicit JDBC transactions when
 * creating orders or updating order status alongside status history.
 */
public class JdbcOrderDao implements OrderDao {

    private static final Logger log = LoggerFactory.getLogger(JdbcOrderDao.class);

    private static final String SQL_INSERT_ORDER =
            "INSERT INTO orders (customer_name, product_name, quantity, total_amount, status, created_by) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_INSERT_HISTORY =
            "INSERT INTO order_status_history (order_id, old_status, new_status, changed_by) VALUES (?, ?, ?, ?)";

    private static final String SQL_BASE_SELECT =
            "SELECT o.id, o.customer_name, o.product_name, o.quantity, o.total_amount, o.status, " +
            "o.created_at, o.updated_at, o.created_by, u.name AS created_by_name " +
            "FROM orders o JOIN users u ON o.created_by = u.id ";

    private static final String SQL_FIND_BY_ID = SQL_BASE_SELECT + "WHERE o.id = ?";

    private static final String SQL_UPDATE_DETAILS =
            "UPDATE orders SET customer_name = ?, product_name = ?, quantity = ?, total_amount = ?, " +
            "updated_at = CURRENT_TIMESTAMP WHERE id = ?";

    private static final String SQL_UPDATE_STATUS =
            "UPDATE orders SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND status = ?";

    private static final String SQL_FIND_HISTORY =
            "SELECT h.id, h.order_id, h.old_status, h.new_status, h.changed_by, " +
            "u.name AS changed_by_name, h.changed_at " +
            "FROM order_status_history h JOIN users u ON h.changed_by = u.id " +
            "WHERE h.order_id = ? ORDER BY h.changed_at ASC, h.id ASC";

    private final DataSource dataSource;

    public JdbcOrderDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Order createWithHistory(Order order, long createdByUserId) {
        Connection conn = null;
        try {
            conn = dataSource.getConnection();
            conn.setAutoCommit(false);

            long generatedOrderId;
            try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_ORDER, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, order.getCustomerName());
                ps.setString(2, order.getProductName());
                ps.setInt(3, order.getQuantity());
                ps.setBigDecimal(4, order.getTotalAmount());
                ps.setString(5, OrderStatus.CREATED.name());
                ps.setLong(6, createdByUserId);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Creating order failed, no ID generated.");
                    }
                    generatedOrderId = keys.getLong(1);
                }
            }

            try (PreparedStatement historyPs = conn.prepareStatement(SQL_INSERT_HISTORY)) {
                historyPs.setLong(1, generatedOrderId);
                historyPs.setNull(2, Types.VARCHAR);
                historyPs.setString(3, OrderStatus.CREATED.name());
                historyPs.setLong(4, createdByUserId);
                historyPs.executeUpdate();
            }

            conn.commit();
            return findById(generatedOrderId).orElseThrow(() ->
                    new IllegalStateException("Order created but could not be reloaded: " + generatedOrderId));
        } catch (SQLException e) {
            JdbcHelper.rollbackQuietly(conn);
            log.error("Transaction failed during order creation", e);
            throw JdbcHelper.translateSqlException("Unable to create order.", e);
        } finally {
            JdbcHelper.restoreAutoCommitQuietly(conn);
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    @Override
    public Optional<Order> findById(long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapOrderRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Error finding order id={}", id, e);
            throw JdbcHelper.translateSqlException("Unable to load order details.", e);
        }
    }

    @Override
    public PagedResult<Order> findOrders(Long createdByFilter, OrderStatus statusFilter,
                                         Long searchOrderId, int page, int size) {
        StringBuilder whereClause = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (createdByFilter != null) {
            whereClause.append(" AND o.created_by = ?");
            params.add(createdByFilter);
        }
        if (statusFilter != null) {
            whereClause.append(" AND o.status = ?");
            params.add(statusFilter.name());
        }
        if (searchOrderId != null) {
            whereClause.append(" AND o.id = ?");
            params.add(searchOrderId);
        }

        String countSql = "SELECT COUNT(*) FROM orders o" + whereClause;
        String dataSql = SQL_BASE_SELECT + whereClause + " ORDER BY o.created_at DESC, o.id DESC LIMIT ? OFFSET ?";

        try (Connection conn = dataSource.getConnection()) {
            long totalElements = 0;
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                bindParameters(countPs, params);
                try (ResultSet rs = countPs.executeQuery()) {
                    if (rs.next()) {
                        totalElements = rs.getLong(1);
                    }
                }
            }

            List<Order> items = new ArrayList<>();
            int offset = (page - 1) * size;
            try (PreparedStatement dataPs = conn.prepareStatement(dataSql)) {
                List<Object> dataParams = new ArrayList<>(params);
                dataParams.add(size);
                dataParams.add(offset);
                bindParameters(dataPs, dataParams);

                try (ResultSet rs = dataPs.executeQuery()) {
                    while (rs.next()) {
                        items.add(mapOrderRow(rs));
                    }
                }
            }

            return new PagedResult<>(items, page, size, totalElements);
        } catch (SQLException e) {
            log.error("Error querying orders", e);
            throw JdbcHelper.translateSqlException("Unable to retrieve orders.", e);
        }
    }

    @Override
    public boolean updateDetails(Order order) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_DETAILS)) {
            ps.setString(1, order.getCustomerName());
            ps.setString(2, order.getProductName());
            ps.setInt(3, order.getQuantity());
            ps.setBigDecimal(4, order.getTotalAmount());
            ps.setLong(5, order.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Error updating order details id={}", order.getId(), e);
            throw JdbcHelper.translateSqlException("Unable to update order details.", e);
        }
    }

    @Override
    public Order updateStatusWithHistory(long orderId, OrderStatus oldStatus, OrderStatus newStatus, long changedByUserId) {
        Connection conn = null;
        try {
            conn = dataSource.getConnection();
            conn.setAutoCommit(false);

            int updatedRows;
            try (PreparedStatement updatePs = conn.prepareStatement(SQL_UPDATE_STATUS)) {
                updatePs.setString(1, newStatus.name());
                updatePs.setLong(2, orderId);
                updatePs.setString(3, oldStatus.name());
                updatedRows = updatePs.executeUpdate();
            }

            if (updatedRows == 0) {
                conn.rollback();
                throw new InvalidStatusTransitionException(
                        "Order status changed concurrently or order no longer in status " + oldStatus);
            }

            try (PreparedStatement historyPs = conn.prepareStatement(SQL_INSERT_HISTORY)) {
                historyPs.setLong(1, orderId);
                historyPs.setString(2, oldStatus.name());
                historyPs.setString(3, newStatus.name());
                historyPs.setLong(4, changedByUserId);
                historyPs.executeUpdate();
            }

            conn.commit();
            return findById(orderId).orElseThrow(() ->
                    new ResourceNotFoundException("Order not found: " + orderId));
        } catch (SQLException e) {
            JdbcHelper.rollbackQuietly(conn);
            log.error("Transaction failed while updating status for order id={}", orderId, e);
            throw JdbcHelper.translateSqlException("Unable to update order status.", e);
        } finally {
            JdbcHelper.restoreAutoCommitQuietly(conn);
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    @Override
    public List<OrderStatusHistory> findHistoryByOrderId(long orderId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_HISTORY)) {
            ps.setLong(1, orderId);
            List<OrderStatusHistory> history = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderStatusHistory entry = new OrderStatusHistory();
                    entry.setId(rs.getLong("id"));
                    entry.setOrderId(rs.getLong("order_id"));
                    String oldStr = rs.getString("old_status");
                    entry.setOldStatus(oldStr == null ? null : OrderStatus.fromString(oldStr));
                    entry.setNewStatus(OrderStatus.fromString(rs.getString("new_status")));
                    entry.setChangedBy(rs.getLong("changed_by"));
                    entry.setChangedByName(rs.getString("changed_by_name"));
                    entry.setChangedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("changed_at")));
                    history.add(entry);
                }
            }
            return history;
        } catch (SQLException e) {
            log.error("Error loading status history for order id={}", orderId, e);
            throw JdbcHelper.translateSqlException("Unable to load order status history.", e);
        }
    }

    @Override
    public DashboardSummary getDashboardSummary(Long createdByFilter, int recentLimit) {
        String filterClause = createdByFilter != null ? " WHERE created_by = ?" : "";
        String aggSql = "SELECT status, COUNT(*) AS cnt FROM orders" + filterClause + " GROUP BY status";

        DashboardSummary summary = new DashboardSummary();
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(aggSql)) {
                if (createdByFilter != null) {
                    ps.setLong(1, createdByFilter);
                }
                long total = 0;
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        OrderStatus status = OrderStatus.fromString(rs.getString("status"));
                        long count = rs.getLong("cnt");
                        total += count;
                        switch (status) {
                            case CREATED -> summary.setCreatedCount(count);
                            case PROCESSING -> summary.setProcessingCount(count);
                            case SHIPPED -> summary.setShippedCount(count);
                            case DELIVERED -> summary.setDeliveredCount(count);
                            case CANCELLED -> summary.setCancelledOrders(count);
                        }
                    }
                }
                summary.setTotalOrders(total);
                summary.setPendingOrders(
                        summary.getCreatedCount() + summary.getProcessingCount() + summary.getShippedCount());
                summary.setCompletedOrders(summary.getDeliveredCount());
            }

            PagedResult<Order> recent = findOrders(createdByFilter, null, null, 1, recentLimit);
            summary.setRecentOrders(recent.getItems());
            return summary;
        } catch (SQLException e) {
            log.error("Error building dashboard summary", e);
            throw JdbcHelper.translateSqlException("Unable to load dashboard summary.", e);
        }
    }

    private void bindParameters(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object param = params.get(i);
            if (param instanceof Long l) {
                ps.setLong(i + 1, l);
            } else if (param instanceof Integer n) {
                ps.setInt(i + 1, n);
            } else {
                ps.setString(i + 1, String.valueOf(param));
            }
        }
    }

    private Order mapOrderRow(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setId(rs.getLong("id"));
        order.setCustomerName(rs.getString("customer_name"));
        order.setProductName(rs.getString("product_name"));
        order.setQuantity(rs.getInt("quantity"));
        order.setTotalAmount(rs.getBigDecimal("total_amount"));
        order.setStatus(OrderStatus.fromString(rs.getString("status")));
        order.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        order.setUpdatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at")));
        order.setCreatedBy(rs.getLong("created_by"));
        order.setCreatedByName(rs.getString("created_by_name"));
        return order;
    }
}
