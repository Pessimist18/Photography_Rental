-- 多库存器材 + 独占人员服务预约改造（MySQL 8.0+）。
--
-- HISTORICAL MANUAL MIGRATION - DO NOT EXECUTE.
-- This file is retained only for audit history. The authoritative Flyway
-- migrations are in db/schema (V1, V2, V3); this legacy directory is not in
-- the configured Flyway location.

-- 1. 订单明细增加统一资源标识，保留原器材字段用于历史展示。
ALTER TABLE order_item
    ADD COLUMN resource_type VARCHAR(32) NULL AFTER order_id,
    ADD COLUMN resource_id BIGINT NULL AFTER resource_type,
    ADD COLUMN resource_name VARCHAR(255) NULL AFTER resource_id,
    MODIFY COLUMN equipment_id BIGINT NULL,
    MODIFY COLUMN equipment_name VARCHAR(255) NULL;

UPDATE order_item
SET resource_type = 'EQUIPMENT',
    resource_id = equipment_id,
    resource_name = equipment_name
WHERE resource_type IS NULL
  AND equipment_id IS NOT NULL;

ALTER TABLE order_item
    MODIFY COLUMN resource_type VARCHAR(32) NOT NULL,
    MODIFY COLUMN resource_id BIGINT NOT NULL;

CREATE INDEX idx_order_item_resource
    ON order_item (resource_type, resource_id);

-- 2. 档期增加统一资源标识和数量；旧数据每条档期视为一个器材占用单位。
ALTER TABLE schedule
    ADD COLUMN resource_type VARCHAR(32) NULL AFTER equipment_id,
    ADD COLUMN resource_id BIGINT NULL AFTER resource_type,
    ADD COLUMN quantity INT NOT NULL DEFAULT 1 AFTER resource_id,
    MODIFY COLUMN equipment_id BIGINT NULL;

UPDATE schedule
SET resource_type = 'EQUIPMENT',
    resource_id = equipment_id,
    quantity = 1
WHERE resource_type IS NULL
  AND equipment_id IS NOT NULL;

ALTER TABLE schedule
    MODIFY COLUMN resource_type VARCHAR(32) NOT NULL,
    MODIFY COLUMN resource_id BIGINT NOT NULL;

CREATE INDEX idx_schedule_resource_period
    ON schedule (resource_type, resource_id, status, start_time, end_time);

-- 3. 旧逻辑会在下单时直接递减 available_stock。
-- 新逻辑把 available_stock 当作该资源的时段容量上限，因此将其恢复为总库存。
UPDATE equipment
SET available_stock = stock
WHERE stock IS NOT NULL;

-- 4. 人员基础表。
CREATE TABLE photographer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    avatar VARCHAR(500) NULL,
    description TEXT NULL,
    daily_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    deposit DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_photographer_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE makeup_artist (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    avatar VARCHAR(500) NULL,
    description TEXT NULL,
    daily_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    deposit DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_makeup_artist_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
