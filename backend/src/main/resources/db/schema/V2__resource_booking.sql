-- Versioned resource-booking upgrade derived from 20261208_resource_booking.sql.
-- This migration intentionally does not reset equipment.available_stock because
-- that column may contain operational data requiring an explicit capacity audit.

-- 1. Order item polymorphic resource fields.
ALTER TABLE `order_item`
    ADD COLUMN `resource_type` VARCHAR(32) NULL AFTER `order_id`,
    ADD COLUMN `resource_id` BIGINT NULL AFTER `resource_type`,
    ADD COLUMN `resource_name` VARCHAR(255) NULL AFTER `resource_id`,
    MODIFY COLUMN `equipment_id` BIGINT NULL,
    MODIFY COLUMN `equipment_name` VARCHAR(255) NULL;

UPDATE `order_item`
SET `resource_type` = 'EQUIPMENT',
    `resource_id` = `equipment_id`,
    `resource_name` = `equipment_name`
WHERE `resource_type` IS NULL
  AND `equipment_id` IS NOT NULL;

ALTER TABLE `order_item`
    MODIFY COLUMN `resource_type` VARCHAR(32) NOT NULL,
    MODIFY COLUMN `resource_id` BIGINT NOT NULL;

CREATE INDEX `idx_order_item_resource`
    ON `order_item` (`resource_type`, `resource_id`);

-- 2. Schedule polymorphic resource fields. Legacy schedules represent one
-- equipment unit each.
ALTER TABLE `schedule`
    ADD COLUMN `resource_type` VARCHAR(32) NULL AFTER `equipment_id`,
    ADD COLUMN `resource_id` BIGINT NULL AFTER `resource_type`,
    ADD COLUMN `quantity` INT NOT NULL DEFAULT 1 AFTER `resource_id`,
    MODIFY COLUMN `equipment_id` BIGINT NULL;

UPDATE `schedule`
SET `resource_type` = 'EQUIPMENT',
    `resource_id` = `equipment_id`,
    `quantity` = 1
WHERE `resource_type` IS NULL
  AND `equipment_id` IS NOT NULL;

ALTER TABLE `schedule`
    MODIFY COLUMN `resource_type` VARCHAR(32) NOT NULL,
    MODIFY COLUMN `resource_id` BIGINT NOT NULL;

CREATE INDEX `idx_schedule_resource_period`
    ON `schedule` (`resource_type`, `resource_id`, `status`, `start_time`, `end_time`);

-- 3. Bookable personnel resource tables.
CREATE TABLE `photographer` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `avatar` VARCHAR(500) DEFAULT NULL,
    `description` TEXT,
    `daily_price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `deposit` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `status` VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_photographer_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Photographer';

CREATE TABLE `makeup_artist` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `avatar` VARCHAR(500) DEFAULT NULL,
    `description` TEXT,
    `daily_price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `deposit` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `status` VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_makeup_artist_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Makeup artist';
