-- 摄影师、化妆师历史演示数据。
--
-- HISTORICAL DEMO DATA - DO NOT EXECUTE.
-- The current optional demo source is db/demo/V100__personnel_demo_seed.sql;
-- this legacy seed is retained only for audit history.

INSERT INTO photographer (
    name,
    avatar,
    description,
    daily_price,
    deposit,
    status
)
SELECT
    '林一',
    NULL,
    '擅长人像、情侣写真和室内棚拍，提供拍摄策划与基础引导。',
    899.00,
    200.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM photographer WHERE name = '林一'
);

INSERT INTO photographer (
    name,
    avatar,
    description,
    daily_price,
    deposit,
    status
)
SELECT
    '周岚',
    NULL,
    '擅长婚礼跟拍、纪实现场和自然光人像。',
    1299.00,
    300.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM photographer WHERE name = '周岚'
);

INSERT INTO makeup_artist (
    name,
    avatar,
    description,
    daily_price,
    deposit,
    status
)
SELECT
    '苏禾',
    NULL,
    '擅长清新日常妆、写真妆和发型造型。',
    599.00,
    100.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM makeup_artist WHERE name = '苏禾'
);

INSERT INTO makeup_artist (
    name,
    avatar,
    description,
    daily_price,
    deposit,
    status
)
SELECT
    '陈汐',
    NULL,
    '擅长婚礼妆、复古妆和长时间持妆造型。',
    899.00,
    200.00,
    'AVAILABLE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM makeup_artist WHERE name = '陈汐'
);

-- 执行后可使用以下查询核对数据。
SELECT id, name, daily_price, deposit, status, created_at
FROM photographer
ORDER BY id;

SELECT id, name, daily_price, deposit, status, created_at
FROM makeup_artist
ORDER BY id;
