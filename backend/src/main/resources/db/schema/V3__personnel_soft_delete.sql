-- Phase 4: preserve personnel rows for historical order references.
-- Deletion becomes logical so order_item snapshots and future audit queries
-- never depend on a physically removed personnel record.

ALTER TABLE `photographer`
    ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '0=active, 1=logically deleted',
    ADD INDEX `idx_photographer_deleted_status` (`deleted`, `status`);

ALTER TABLE `makeup_artist`
    ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '0=active, 1=logically deleted',
    ADD INDEX `idx_makeup_artist_deleted_status` (`deleted`, `status`);
