-- Read-only preflight for a database that already matches the current resource
-- booking schema and is being considered for a Flyway baseline at version 2.

SELECT VERSION() AS mysql_version, DATABASE() AS database_name;

SELECT
    expected.table_name,
    COUNT(actual.table_name) AS present
FROM (
    SELECT 'user' AS table_name
    UNION ALL SELECT 'category'
    UNION ALL SELECT 'equipment'
    UNION ALL SELECT 'equipment_image'
    UNION ALL SELECT 'order'
    UNION ALL SELECT 'order_item'
    UNION ALL SELECT 'schedule'
    UNION ALL SELECT 'photographer'
    UNION ALL SELECT 'makeup_artist'
    UNION ALL SELECT 'maintenance_record'
    UNION ALL SELECT 'sys_config'
) expected
LEFT JOIN information_schema.tables actual
    ON actual.table_schema = DATABASE()
   AND actual.table_name = expected.table_name
GROUP BY expected.table_name
ORDER BY expected.table_name;

SELECT
    expected.table_name,
    expected.column_name,
    expected.column_type,
    actual.is_nullable,
    actual.column_default
FROM (
    SELECT 'order_item' AS table_name, 'resource_type' AS column_name, 'varchar(32)' AS column_type
    UNION ALL SELECT 'order_item', 'resource_id', 'bigint'
    UNION ALL SELECT 'order_item', 'resource_name', 'varchar(255)'
    UNION ALL SELECT 'schedule', 'resource_type', 'varchar(32)'
    UNION ALL SELECT 'schedule', 'resource_id', 'bigint'
    UNION ALL SELECT 'schedule', 'quantity', 'int'
    UNION ALL SELECT 'equipment', 'images', 'json'
) expected
LEFT JOIN information_schema.columns actual
    ON actual.table_schema = DATABASE()
   AND actual.table_name = expected.table_name
   AND actual.column_name = expected.column_name
ORDER BY expected.table_name, expected.column_name;

SELECT
    expected.table_name,
    expected.index_name,
    GROUP_CONCAT(actual.column_name ORDER BY actual.seq_in_index) AS index_columns
FROM (
    SELECT 'order_item' AS table_name, 'idx_order_item_resource' AS index_name
    UNION ALL SELECT 'schedule', 'idx_schedule_resource_period'
    UNION ALL SELECT 'schedule', 'idx_equipment_time'
) expected
LEFT JOIN information_schema.statistics actual
    ON actual.table_schema = DATABASE()
   AND actual.table_name = expected.table_name
   AND actual.index_name = expected.index_name
GROUP BY expected.table_name, expected.index_name
ORDER BY expected.table_name, expected.index_name;

SELECT
    resource_type,
    COUNT(*) AS row_count,
    SUM(quantity) AS quantity_sum
FROM `schedule`
GROUP BY resource_type
ORDER BY resource_type;

SELECT
    resource_type,
    COUNT(*) AS row_count
FROM `order_item`
GROUP BY resource_type
ORDER BY resource_type;
