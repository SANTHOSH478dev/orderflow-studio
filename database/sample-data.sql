-- ============================================================================
-- OrderPulse Sample Seed Data (Demo Only - Fictional Data)
-- Demo Login Credentials:
--   ADMIN : admin@orderpulse.demo / Admin@123
--   USER  : user@orderpulse.demo  / User@123
--   USER  : priya@orderpulse.demo / User@123
-- ============================================================================

USE orderpulse_db;

INSERT INTO users (id, name, email, password_hash, role) VALUES
(1, 'Demo Admin', 'admin@orderpulse.demo', '$2a$12$UxBE1slJeiT16CDBPOQoJOMrJMNupcWH7hloiExbKHXnj35aBz.FG', 'ADMIN'),
(2, 'Aarav Sharma', 'user@orderpulse.demo', '$2a$12$I03z/gCirJk3sLhXyG.eO.d7/gb2/gkeWB1cdAfTu047y/QijTgQi', 'USER'),
(3, 'Priya Nair', 'priya@orderpulse.demo', '$2a$12$I03z/gCirJk3sLhXyG.eO.d7/gb2/gkeWB1cdAfTu047y/QijTgQi', 'USER');

INSERT INTO orders (id, customer_name, product_name, quantity, total_amount, status, created_by) VALUES
(1001, 'Northwind Demo Retail', 'Cloud Sensor Kit', 3, 449.97, 'DELIVERED', 2),
(1002, 'Contoso Logistics', 'Barcode Scanner Pro', 5, 625.00, 'SHIPPED', 2),
(1003, 'Fabrikam Manufacturing', 'Edge Telemetry Hub', 2, 899.50, 'PROCESSING', 2),
(1004, 'Tailspin Toys Demo', 'Thermal Label Printer', 1, 189.00, 'CREATED', 2),
(1005, 'Wingtip Hardware', 'Industrial Tablet Mount', 4, 316.00, 'CANCELLED', 2),
(1006, 'AdventureWorks Lab', 'Smart Warehouse Beacon', 10, 550.00, 'CREATED', 2),
(1007, 'BlueYonder Demo', 'RFID Reader Module', 2, 740.00, 'PROCESSING', 3),
(1008, 'Litware Systems', 'Rack Temperature Probe', 6, 294.00, 'DELIVERED', 3),
(1009, 'Woodgrove Demo Store', 'POS Receipt Terminal', 2, 410.00, 'SHIPPED', 3),
(1010, 'Proseware Inc', 'USB-C Dock Station', 8, 960.00, 'CREATED', 3),
(1011, 'Alpine Demo Supply', 'Pallet Scale Sensor', 1, 1250.00, 'PROCESSING', 1),
(1012, 'Fourth Coffee Demo', 'Smart Inventory Tag Pack', 15, 225.00, 'DELIVERED', 2);

INSERT INTO order_status_history (order_id, old_status, new_status, changed_by) VALUES
(1001, NULL, 'CREATED', 2),
(1001, 'CREATED', 'PROCESSING', 1),
(1001, 'PROCESSING', 'SHIPPED', 1),
(1001, 'SHIPPED', 'DELIVERED', 1),

(1002, NULL, 'CREATED', 2),
(1002, 'CREATED', 'PROCESSING', 1),
(1002, 'PROCESSING', 'SHIPPED', 1),

(1003, NULL, 'CREATED', 2),
(1003, 'CREATED', 'PROCESSING', 1),

(1004, NULL, 'CREATED', 2),

(1005, NULL, 'CREATED', 2),
(1005, 'CREATED', 'CANCELLED', 2),

(1006, NULL, 'CREATED', 2),

(1007, NULL, 'CREATED', 3),
(1007, 'CREATED', 'PROCESSING', 1),

(1008, NULL, 'CREATED', 3),
(1008, 'CREATED', 'PROCESSING', 1),
(1008, 'PROCESSING', 'SHIPPED', 1),
(1008, 'SHIPPED', 'DELIVERED', 1),

(1009, NULL, 'CREATED', 3),
(1009, 'CREATED', 'PROCESSING', 1),
(1009, 'PROCESSING', 'SHIPPED', 1),

(1010, NULL, 'CREATED', 3),
(1011, NULL, 'CREATED', 1),
(1011, 'CREATED', 'PROCESSING', 1),

(1012, NULL, 'CREATED', 2),
(1012, 'CREATED', 'PROCESSING', 1),
(1012, 'PROCESSING', 'SHIPPED', 1),
(1012, 'SHIPPED', 'DELIVERED', 1);
