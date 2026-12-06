package com.orderpulse.dao;

import com.orderpulse.model.DashboardSummary;
import com.orderpulse.model.Order;
import com.orderpulse.model.OrderStatus;
import com.orderpulse.model.OrderStatusHistory;
import com.orderpulse.model.PagedResult;
import com.orderpulse.model.Role;
import com.orderpulse.model.User;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DAO Integration Tests.
 * Uses real MySQL when TEST_DB_URL is set (e.g., in GitHub Actions CI with MySQL 8),
 * and automatically falls back to H2 in MySQL compatibility mode when running offline without MySQL.
 */
class JdbcDaoIT {

    private static HikariDataSource dataSource;
    private static JdbcUserDao userDao;
    private static JdbcOrderDao orderDao;

    @BeforeAll
    static void initDatabase() throws SQLException {
        String testDbUrl = System.getenv("TEST_DB_URL");
        String testDbUser = System.getenv("TEST_DB_USER");
        String testDbPassword = System.getenv("TEST_DB_PASSWORD");

        HikariConfig config = new HikariConfig();
        if (testDbUrl != null && !testDbUrl.isBlank()) {
            config.setJdbcUrl(testDbUrl);
            config.setUsername(testDbUser != null ? testDbUser : "root");
            config.setPassword(testDbPassword != null ? testDbPassword : "");
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        } else {
            // H2 in MySQL mode for local offline verification
            config.setJdbcUrl("jdbc:h2:mem:orderpulse_it;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
            config.setUsername("sa");
            config.setPassword("");
            config.setDriverClassName("org.h2.Driver");
        }

        dataSource = new HikariDataSource(config);
        userDao = new JdbcUserDao(dataSource);
        orderDao = new JdbcOrderDao(dataSource);

        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL,
                        email VARCHAR(150) NOT NULL UNIQUE,
                        password_hash VARCHAR(255) NOT NULL,
                        role VARCHAR(20) NOT NULL DEFAULT 'USER',
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS orders (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        customer_name VARCHAR(120) NOT NULL,
                        product_name VARCHAR(150) NOT NULL,
                        quantity INT NOT NULL,
                        total_amount DECIMAL(10,2) NOT NULL,
                        status VARCHAR(20) NOT NULL DEFAULT 'CREATED',
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        created_by BIGINT NOT NULL,
                        CONSTRAINT fk_orders_created_by FOREIGN KEY (created_by) REFERENCES users(id)
                    )
                    """);
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS order_status_history (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        order_id BIGINT NOT NULL,
                        old_status VARCHAR(20) NULL,
                        new_status VARCHAR(20) NOT NULL,
                        changed_by BIGINT NOT NULL,
                        changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT fk_history_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
                        CONSTRAINT fk_history_changed_by FOREIGN KEY (changed_by) REFERENCES users(id)
                    )
                    """);
        }
    }

    @BeforeEach
    void cleanTables() throws SQLException {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM order_status_history");
            stmt.execute("DELETE FROM orders");
            stmt.execute("DELETE FROM users");
        }
    }

    @AfterAll
    static void closeDatabase() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void createFindAndUpdateOrderStatusWithTransactionHistory() {
        User user = new User();
        user.setName("Test Buyer");
        user.setEmail("buyer@orderpulse.demo");
        user.setPasswordHash("$2a$12$dummyhashvalueforintegrationtest1234567890123456");
        user.setRole(Role.USER);
        User savedUser = userDao.create(user);

        Optional<User> loadedUser = userDao.findByEmail("BUYER@ORDERPULSE.DEMO");
        assertTrue(loadedUser.isPresent());
        assertEquals(savedUser.getId(), loadedUser.get().getId());

        Order order = new Order();
        order.setCustomerName("Acme Demo Corp");
        order.setProductName("Telemetry Gateway");
        order.setQuantity(4);
        order.setTotalAmount(new BigDecimal("499.95"));

        Order created = orderDao.createWithHistory(order, savedUser.getId());
        assertEquals(OrderStatus.CREATED, created.getStatus());
        assertEquals(new BigDecimal("499.95"), created.getTotalAmount());

        Order processing = orderDao.updateStatusWithHistory(
                created.getId(), OrderStatus.CREATED, OrderStatus.PROCESSING, savedUser.getId());
        assertEquals(OrderStatus.PROCESSING, processing.getStatus());

        List<OrderStatusHistory> history = orderDao.findHistoryByOrderId(created.getId());
        assertEquals(2, history.size());
        assertEquals(OrderStatus.CREATED, history.get(0).getNewStatus());
        assertEquals(OrderStatus.CREATED, history.get(1).getOldStatus());
        assertEquals(OrderStatus.PROCESSING, history.get(1).getNewStatus());

        PagedResult<Order> paged = orderDao.findOrders(savedUser.getId(), OrderStatus.PROCESSING, null, 1, 10);
        assertEquals(1, paged.getTotalElements());
        assertEquals(1, paged.getItems().size());

        DashboardSummary summary = orderDao.getDashboardSummary(savedUser.getId(), 5);
        assertEquals(1, summary.getTotalOrders());
        assertEquals(1, summary.getProcessingCount());
        assertEquals(1, summary.getPendingOrders());
    }
}
