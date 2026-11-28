-- Migration for databases created with the Review 1 schema (no customers.role column).
-- Run once:  mysql -u <user> -p trend_mart < database/migrations/001_add_customer_role.sql
-- (MySQL has no "ADD COLUMN IF NOT EXISTS"; if you see "Duplicate column name 'role'" the
--  migration was already applied and you can ignore it.)

USE trend_mart;

ALTER TABLE customers
  ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER' AFTER address;

ALTER TABLE customers
  ADD CONSTRAINT chk_customers_role CHECK (role IN ('CUSTOMER', 'ADMIN'));

ALTER TABLE orders
  ADD CONSTRAINT chk_orders_status CHECK (status IN ('PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'));
