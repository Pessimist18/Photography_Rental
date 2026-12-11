# 人员头像替换清单

生成版本：`20261210123459`。替换只做方向校正、黑白统一、比例裁切、锐化和 WebP 导出；未生成新脸、未重绘、未修改五官。

## 素材盘点

文件夹 `C:/Users/Q/Desktop/Text/mono-portrait-series` 递归有效人像正好 5 张；无 RAW/JPG 成对文件、无重复哈希、无透明通道、无水印；全部为单人肖像。原始尺寸均为 3072×3840（3:4），EXIF 方向标记为无，色彩空间为 sRGB。

| 照片原文件 | 大小 | 像素 | SHA-256 摘要 | 判定 |
|---|---:|---|---|---|
| `C:/Users/Q/Desktop/Text/mono-portrait-series/mono_work_01.jpg` | 2,867,624 B | 3072×3840 | `33ba67c56248b93ecb56b97235345bbe3d66cd0658c7e56dd7e7722e23d0d970` | 摄影师 1 |
| `C:/Users/Q/Desktop/Text/mono-portrait-series/mono_work_02.jpg` | 3,063,635 B | 3072×3840 | `3a904bbe7401f77b8591fd977143cd036d4db8571e01cb734520a1d48ffcd3bd` | 摄影师 2 |
| `C:/Users/Q/Desktop/Text/mono-portrait-series/mono_work_03.jpg` | 2,913,148 B | 3072×3840 | `64cd50b23fdaaab5537b7ed170f13bfb556af1a1aee68bdf707f7d42c8fd49de` | 化妆师 1 |
| `C:/Users/Q/Desktop/Text/mono-portrait-series/mono_work_04.jpg` | 2,971,012 B | 3072×3840 | `ea70b59016d0bebb5ec6e947ee6c8c5411872a648b40a5068048b4c819a12f7a` | 化妆师 2 |
| `C:/Users/Q/Desktop/Text/mono-portrait-series/mono_work_05.jpg` | 3,283,305 B | 3072×3840 | `dee9165615156d75e0fdaf7ec2aeeb298bf4318c57c31fdbb7b455ebcf5e5ef0` | 化妆师 3 |

## 映射与输出

| 照片原文件 | 类型 | ID | 姓名 | 匹配依据 | 置信度 | 新文件 | 尺寸/比例 | alt | 状态 |
|---|---|---:|---|---|---|---|---|---|---|
| `mono_work_01.jpg` | 摄影师 | 1 | 林一 | 自然排序 + 列表顺序 | 高 | `personnel--photographer--1--lin-yi-1600.webp` | 1600×2133 / 3:4；另含 960、480 与三档 1:1 头像 | 摄影师 林一 | 已替换 |
| `mono_work_02.jpg` | 摄影师 | 2 | 周岚 | 自然排序 + 列表顺序 | 高 | `personnel--photographer--2--zhou-lan-1600.webp` | 1600×2133 / 3:4；另含 960、480 与三档 1:1 头像 | 摄影师 周岚 | 已替换 |
| `mono_work_03.jpg` | 化妆师 | 3 | 1 | 列表顺序（价格升序、同价 ID 升序） | 中 | `personnel--makeup-artist--3--1-1600.webp` | 1600×2133 / 3:4；另含 960、480 与三档 1:1 头像 | 化妆师 1 | 已替换 |
| `mono_work_04.jpg` | 化妆师 | 1 | 苏禾 | 列表顺序（价格升序、同价 ID 升序） | 高 | `personnel--makeup-artist--1--su-he-1600.webp` | 1600×2133 / 3:4；另含 960、480 与三档 1:1 头像 | 化妆师 苏禾 | 已替换 |
| `mono_work_05.jpg` | 化妆师 | 2 | 陈汐 | 列表顺序（价格升序、同价 ID 升序） | 高 | `personnel--makeup-artist--2--chen-xi-1600.webp` | 1600×2133 / 3:4；另含 960、480 与三档 1:1 头像 | 化妆师 陈汐 | 已替换 |

每人导出 3:4 主图和 1:1 头像各 480/960/1600 三档；uploads 与前端兜底目录各 30 个文件，合计 60 个。所有文件为 WebP、灰度 sRGB、无透明；最大单张 289,524 B，低于 300,000 B。数据库 avatar 使用带 `?v=20261210123459` 的 1600px 主图；前端 API 优先，`ResourceImage` 会生成同版本 480/960/1600 srcset，同名前端资源仅作破图兜底。

## 待确认记录

- 化妆师 ID 3 当前记录名为 `1`，描述为空；图片映射按可用人员列表顺序执行，但建议后台先改成正式姓名，再决定是否重跑同步。当前替换不因这个占位名阻断。

## 回滚

1. 备份目录：`uploads/_backup/personnel-portraits-20261210123459`。
2. 一键回滚：`node scripts/sync-personnel-portraits.mjs --rollback "uploads/_backup/personnel-portraits-20261210123459"`。
3. 手工 SQL 回滚：在项目根目录执行备份目录中的 `rollback.sql`；首次替换前五个 avatar 字段均为 NULL。
4. 回滚会恢复 avatar 字段和旧头像文件；首次替换前旧字段均为 NULL，脚本会移除本次新增文件。回滚后如浏览器仍有缓存，可用硬刷新或清除站点缓存。

## 验证

- MySQL/公开 API 中 2 位摄影师、3 位化妆师的 avatar 均指向新版本 URL，其余字段未改。
- 15 个 480/960/1600 主图 URL 后端响应均为 HTTP 200、`Content-Type: image/webp`。
- Playwright 视觉审计覆盖首页、摄影/化妆列表、5 个人员详情和后台摄影/化妆管理，共 40 张截图（1440/1024/768/390）：0 破图、0 横向滚动；拱形详情裁切未切头。
- `npm run build` 通过；前端 `npm test` 8/8 通过；后端 `mvn test` 113/113 通过、27 个按现有配置跳过。
- 截图目录：`frontend/visual-audit/personnel-portraits/`。
