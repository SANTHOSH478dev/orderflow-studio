-- ============================================================================
-- OrderPulse Database Schema (MySQL 8.x)
-- Demo Order Management System - No real payments or real customer PII
-- ============================================================================

CREATE DATABASE IF NOT EXISTS orderpulse_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE orderpulse_db;

-- 1. Users table (authentication & role-based access control)
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('USER', 'ADMIN') NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Orders table
CREATE TABLE IF NOT EXISTS orders (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(120) NOT NULL,
    product_name  VARCHAR(150) NOT NULL,
    quantity      INT NOT NULL,
    total_amount  DECIMAL(10, 2) NOT NULL,
    status        ENUM('CREATED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'CREATED',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by    BIGINT NOT NULL,
    CONSTRAINT chk_orders_quantity CHECK (quantity > 0),
    CONSTRAINT chk_orders_total_amount CHECK (total_amount >= 0),
    CONSTRAINT fk_orders_created_by FOREIGN KEY (created_by) REFERENCES users(id)
);

-- Indexes required for filtering, ownership checks, and sorting
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_created_by ON orders(created_by);
CREATE INDEX idx_orders_created_at ON orders(created_at);

-- 3. Order Status History (audit trail updated in the same transaction as orders)
CREATE TABLE IF NOT EXISTS order_status_history (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id    BIGINT NOT NULL,
    old_status  ENUM('CREATED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED') NULL,
    new_status  ENUM('CREATED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED') NOT NULL,
    changed_by  BIGINT NOT NULL,
    changed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_history_changed_by FOREIGN KEY (changed_by) REFERENCES users(id)
);

CREATE INDEX idx_history_order_id ON order_status_history(order_id);
CREATE INDEX idx_history_changed_at ON order_status_history(changed_at);
