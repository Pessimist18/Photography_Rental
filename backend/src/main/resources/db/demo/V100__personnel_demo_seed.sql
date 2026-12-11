-- Optional demo data. Keep this out of the default Flyway location so production
-- and ordinary test databases do not receive sample personnel automatically.

INSERT INTO `photographer` (
    `name`,
    `avatar`,
    `description`,
    `daily_price`,
    `deposit`,
    `status`
)
SELECT
    'Lin Yi',
    NULL,
    'Portrait, couple, and studio photography planning.',
    899.00,
    200.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `photographer` WHERE `name` = 'Lin Yi'
);

INSERT INTO `photographer` (
    `name`,
    `avatar`,
    `description`,
    `daily_price`,
    `deposit`,
    `status`
)
SELECT
    'Zhou Lan',
    NULL,
    'Wedding documentary and natural-light portrait photography.',
    1299.00,
    300.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `photographer` WHERE `name` = 'Zhou Lan'
);

INSERT INTO `makeup_artist` (
    `name`,
    `avatar`,
    `description`,
    `daily_price`,
    `deposit`,
    `status`
)
SELECT
    'Su He',
    NULL,
    'Natural portrait makeup and hair styling.',
    599.00,
    100.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `makeup_artist` WHERE `name` = 'Su He'
);

INSERT INTO `makeup_artist` (
    `name`,
    `avatar`,
    `description`,
    `daily_price`,
    `deposit`,
    `status`
)
SELECT
    'Chen Xi',
    NULL,
    'Wedding and retro makeup with long-wear styling.',
    899.00,
    200.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `makeup_artist` WHERE `name` = 'Chen Xi'
);
