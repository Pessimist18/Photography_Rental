-- Spring Photography Rental baseline schema.
-- V1 intentionally represents the pre-resource-booking schema. V2 upgrades it
-- to the polymorphic EQUIPMENT / PHOTOGRAPHER / MAKEUP_ARTIST resource model.

SET NAMES utf8mb4;

CREATE TABLE `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    `real_name` VARCHAR(50) DEFAULT NULL,
    `phone` VARCHAR(20) DEFAULT NULL,
    `email` VARCHAR(100) DEFAULT NULL,
    `avatar` VARCHAR(255) DEFAULT NULL,
    `role` ENUM('USER','ADMIN') DEFAULT 'USER',
    `status` TINYINT DEFAULT 1 COMMENT '0=disabled, 1=active',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User table';

CREATE TABLE `category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL,
    `icon` VARCHAR(50) DEFAULT NULL COMMENT 'Icon name',
    `sort` INT DEFAULT 0 COMMENT 'Display order',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Equipment category';

CREATE TABLE `equipment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `category_id` BIGINT DEFAULT NULL COMMENT 'Category ID',
    `name` VARCHAR(100) NOT NULL,
    `brand` VARCHAR(50) DEFAULT NULL,
    `model` VARCHAR(100) DEFAULT NULL,
    `description` TEXT,
    `daily_price` DECIMAL(10,2) NOT NULL COMMENT 'Daily rental price',
    `deposit` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Deposit',
    `stock` INT NOT NULL DEFAULT 0 COMMENT 'Total stock',
    `available_stock` INT NOT NULL DEFAULT 0 COMMENT 'Booking capacity for the selected period',
    `images` JSON DEFAULT NULL COMMENT 'Image URL JSON array',
    `status` ENUM('ON_SALE','OFF_SALE','MAINTENANCE') DEFAULT 'ON_SALE',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `category_id` (`category_id`),
    CONSTRAINT `equipment_ibfk_1`
        FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Equipment';

CREATE TABLE `equipment_image` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `equipment_id` BIGINT NOT NULL,
    `url` VARCHAR(500) NOT NULL,
    `sort` INT DEFAULT 0,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_equipment` (`equipment_id`),
    CONSTRAINT `equipment_image_ibfk_1`
        FOREIGN KEY (`equipment_id`) REFERENCES `equipment` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Equipment image';

CREATE TABLE `order` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `order_no` VARCHAR(32) NOT NULL COMMENT 'Order number',
    `user_id` BIGINT NOT NULL,
    `total_amount` DECIMAL(10,2) NOT NULL COMMENT 'Total amount',
    `deposit_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Deposit amount',
    `discount_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT 'Discount amount',
    `actual_amount` DECIMAL(10,2) NOT NULL COMMENT 'Actual payable amount',
    `status` ENUM('PENDING','PAID','RENTING','COMPLETED','CANCELLED','OVERDUE') DEFAULT 'PENDING',
    `start_time` DATETIME NOT NULL COMMENT 'Rental start time',
    `end_time` DATETIME NOT NULL COMMENT 'Rental end time',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT 'Order remark',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `order_no` (`order_no`),
    KEY `user_id` (`user_id`),
    CONSTRAINT `order_ibfk_1`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Order';

CREATE TABLE `order_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `order_id` BIGINT NOT NULL,
    `equipment_id` BIGINT NOT NULL,
    `equipment_name` VARCHAR(255) NOT NULL,
    `daily_price` DECIMAL(10,2) NOT NULL COMMENT 'Daily price snapshot',
    `deposit` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Deposit snapshot',
    `quantity` INT NOT NULL DEFAULT 1,
    `subtotal` DECIMAL(10,2) NOT NULL COMMENT 'Line subtotal',
    PRIMARY KEY (`id`),
    KEY `order_id` (`order_id`),
    KEY `equipment_id` (`equipment_id`),
    CONSTRAINT `order_item_ibfk_1`
        FOREIGN KEY (`order_id`) REFERENCES `order` (`id`) ON DELETE CASCADE,
    CONSTRAINT `order_item_ibfk_2`
        FOREIGN KEY (`equipment_id`) REFERENCES `equipment` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Order item';

CREATE TABLE `schedule` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `equipment_id` BIGINT NOT NULL,
    `order_id` BIGINT NOT NULL,
    `start_time` DATETIME NOT NULL,
    `end_time` DATETIME NOT NULL,
    `status` ENUM('BOOKED','ACTIVE','COMPLETED','CANCELLED') DEFAULT 'BOOKED',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `order_id` (`order_id`),
    KEY `idx_equipment_time` (`equipment_id`,`start_time`,`end_time`),
    CONSTRAINT `schedule_ibfk_1`
        FOREIGN KEY (`equipment_id`) REFERENCES `equipment` (`id`),
    CONSTRAINT `schedule_ibfk_2`
        FOREIGN KEY (`order_id`) REFERENCES `order` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Schedule';

CREATE TABLE `maintenance_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `equipment_id` BIGINT NOT NULL,
    `type` ENUM('DAMAGE','REPAIR','INSPECTION') NOT NULL COMMENT 'Damage/repair/inspection',
    `description` TEXT NOT NULL,
    `cost` DECIMAL(10,2) DEFAULT 0.00 COMMENT 'Maintenance cost',
    `status` ENUM('PENDING','IN_PROGRESS','COMPLETED') DEFAULT 'PENDING',
    `created_by` BIGINT DEFAULT NULL COMMENT 'Creator user ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `equipment_id` (`equipment_id`),
    KEY `created_by` (`created_by`),
    CONSTRAINT `maintenance_record_ibfk_1`
        FOREIGN KEY (`equipment_id`) REFERENCES `equipment` (`id`),
    CONSTRAINT `maintenance_record_ibfk_2`
        FOREIGN KEY (`created_by`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Maintenance record';

CREATE TABLE `sys_config` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `config_key` VARCHAR(50) NOT NULL,
    `config_value` VARCHAR(500) DEFAULT NULL,
    `remark` VARCHAR(200) DEFAULT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='System configuration';
