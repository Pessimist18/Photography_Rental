# Phase 4 核心业务正确性与并发安全变更记录

日期：2026-12-08（Asia/Shanghai）

范围：修复订单并发与库存冲突、订单状态流转、预约时间校验、人员删除保护、收入统计口径、多资源锁顺序和前后端取消规则一致性。本阶段未实现支付或退款系统，未修改 `V1`、`V2` 迁移，未自动提交、推送、重置或删除工作区文件。

## 1. 完成情况

- 下单资源锁顺序固定为 `EQUIPMENT -> PHOTOGRAPHER -> MAKEUP_ARTIST`，同一资源类型按 ID 升序加锁。
- 器材继续使用时段容量语义：锁定器材行后按重叠档期 `quantity` 汇总占用，校验 `已占用 + 本次 <= availableStock`。
- 摄影师、化妆师继续使用独占语义：锁定人员行后拒绝任何 `BOOKED/ACTIVE` 重叠档期。
- 订单、订单明细和档期写入保持同一事务；新增失败注入数据库测试证明全部回滚。
- 订单状态规则集中到 `OrderStatusRules`，所有人工状态入口使用订单行锁和条件状态更新。
- 用户取消统一为仅允许 `PENDING -> CANCELLED`；当前无退款流程，`PAID` 订单不允许用户直接取消。
- 服务端使用可注入 `Clock` 和 `APP_TIME_ZONE` 拒绝过去开始时间，并继续校验结束时间必须晚于开始时间。
- 摄影师、化妆师改为逻辑删除；存在 `BOOKED/ACTIVE` 档期时拒绝删除，历史订单继续使用明细快照。
- 收入趋势改为已完成订单的租金应计额 `total_amount - COALESCE(discount_amount, 0)`，排除可退押金。
- 新增 `V3__personnel_soft_delete.sql`，为人员表增加 `deleted` 字段和索引；`V1`、`V2` 未修改。
- 前端用户取消、归还和管理员审批入口使用共享规则，审批/拒绝失败展示后端错误。
- 后端完整测试、Phase 4 独立 MySQL 专项、前端测试和生产构建均已实际执行。

## 2. 修改前问题清单

| 问题 | 修改前实现 | 风险 | 修改位置 |
| --- | --- | --- | --- |
| 最后一件库存并发超卖 | 下单查询档期占用后进行容量校验，但没有锁定对应器材行。两个事务可以同时读到相同占用并在随后各自写入档期。 | 最后一件器材可能被两个用户同时租走，导致超卖。 | `OrderService.createOrder`、`EquipmentMapper`、`ScheduleMapper` |
| 同一人员并发重复预约 | 摄影师、化妆师冲突查询和档期写入之间没有锁定人员行。 | 两个并发请求可同时通过冲突检查并占用同一人员同一时段。 | `OrderService`、`PhotographerMapper`、`MakeupArtistMapper`、`ScheduleMapper` |
| 多资源锁顺序依赖请求参数 | 按请求条目顺序循环加锁，不同请求可能以相反顺序锁相同资源。 | 高并发下可能形成循环等待和数据库死锁。 | `OrderService.lockResources` |
| 下单失败的一致性缺少验证 | 业务方法已有 `@Transactional`，但没有真实数据库失败注入测试证明订单、明细和档期会全部回滚。 | 回归时可能产生部分订单明细或部分档期。 | `OrderService`、`Phase4OrderRollbackIntegrationTest` |
| 用户取消规则前后端不一致 | 后端允许开始时间前的 `PAID` 订单取消，前端只对 `PENDING` 展示取消按钮；同时没有明确退款处理。 | 接口能力可达但页面不一致；已审批订单取消后可能形成无退款记录的支付语义缺口。 | `OrderService.cancelOrder`、`frontend/src/views/Orders.vue` |
| 重复和并发状态更新缺少条件保护 | 状态操作读取订单后直接更新，未锁定订单行，也未使用旧状态条件更新。 | 重复审批、重复取消、取消与审批竞争时可能产生旧请求覆盖，档期状态也可能不一致。 | `OrderService`、`OrderMapper`、`ScheduleService` |
| 服务端接受过去预约时间 | 仅校验开始时间早于结束时间，没有校验开始时间晚于当前时间。 | 审批后订单可立即进入逾期，产生不合理业务状态。 | `OrderService.createOrder`、`BusinessTimeConfig` |
| 人员物理删除缺少保护 | 摄影师、化妆师删除直接调用 `removeById`，没有检查有效档期。 | 可能删除仍被预约的人员；历史订单只能依赖名称快照，主表引用丢失。 | `PhotographerService`、`MakeupArtistService`、`ScheduleMapper` |
| 收入趋势包含可退押金 | 图表对 `actual_amount` 求和，而 `actual_amount = total_amount + deposit_amount`。 | 把可退押金当成营业收入，图表虚高。 | `OrderMapper.selectRevenueTrend`、`frontend/src/views/admin/Charts.vue` |
| 管理端审批/拒绝失败提示不完整 | 审批和拒绝操作没有统一展示后端业务错误。 | 并发状态变化或非法状态转换时用户看不到明确失败原因。 | `frontend/src/views/admin/OrderManage.vue` |

### 2.1 已支付未开始订单的实际规则

修改前系统没有独立支付流水、退款流水或押金退还记录，`PAID` 仅由管理员审批触发。若允许用户取消 `PAID` 订单，系统无法可靠判断取消前是否已收款、是否应退款、退多少，也无法记录退款结果。

Phase 4 因此采用以下规则：

- 用户只能取消 `PENDING` 订单。
- 管理员只能审批或拒绝 `PENDING` 订单。
- `PAID` 订单不能由用户直接取消。
- 本阶段不实现退款，不伪造退款记录。
- 后续若接入支付/退款，再通过明确业务规则决定是否允许 `PAID` 取消。

## 3. 修改前与修改后规则

| 业务项 | 修改前 | 修改后 |
| --- | --- | --- |
| 器材库存并发 | 校验与写入之间没有器材行锁。 | 先锁器材行，再汇总有效档期数量并写入。 |
| 人员并发预约 | 校验与写入之间没有人员行锁。 | 先锁人员行，再检查 `BOOKED/ACTIVE` 重叠档期。 |
| 多资源锁顺序 | 请求条目顺序。 | 器材、摄影师、化妆师，类型内 ID 升序。 |
| 下单事务 | 已有事务注解，但缺少失败回滚数据库测试。 | 订单、明细、全部档期同事务；失败注入测试验证全回滚。 |
| 用户取消 | `PENDING` 和开始前 `PAID` 后端均可取消。 | 仅 `PENDING`。 |
| 管理员审批/拒绝 | 主要依赖状态读取，缺并发条件保护。 | 仅 `PENDING`，锁订单后加状态条件更新。 |
| 归还 | `RENTING/OVERDUE -> COMPLETED`。 | 保留规则，增加订单行锁、条件更新和重复请求拒绝。 |
| 定时刷新 | 读取候选订单后更新。 | 每单重新锁行并检查当前状态。 |
| 过去预约 | 不拒绝开始时间在过去的数据。 | 服务端拒绝 `startTime <= businessNow`。 |
| 人员删除 | 物理删除。 | 有活动档期拒绝；否则逻辑删除。 |
| 收入趋势 | `SUM(actual_amount)`，包含押金。 | `SUM(total_amount - discount_amount)`，仅 `COMPLETED`，排除押金。 |
| 前端取消入口 | 仅 `PENDING`。 | 仍仅 `PENDING`，与后端新规则一致。 |

## 4. 数据库锁和事务方案

### 4.1 稳定资源加锁顺序

`OrderService.lockResources` 先对订单资源去重并排序：

1. `EQUIPMENT`，按 `resourceId` 升序。
2. `PHOTOGRAPHER`，按 `resourceId` 升序。
3. `MAKEUP_ARTIST`，按 `resourceId` 升序。

加锁使用真实数据库行锁：

- 器材：`SELECT ... FROM equipment WHERE id = ? FOR UPDATE`。
- 摄影师：`SELECT ... FROM photographer WHERE id = ? AND deleted = 0 FOR UPDATE`。
- 化妆师：`SELECT ... FROM makeup_artist WHERE id = ? AND deleted = 0 FOR UPDATE`。

排序只改变锁获取顺序，不改变订单明细和档期展示顺序。订单明细仍按请求条目顺序生成。

### 4.2 器材容量

器材采用时段容量而非直接扣减 `availableStock`：

```sql
SUM(quantity)
WHERE resource_type = 'EQUIPMENT'
  AND resource_id = ?
  AND status IN ('BOOKED', 'ACTIVE')
  AND start_time < targetEnd
  AND end_time > targetStart
```

校验公式：

```text
已占用数量 + 本订单同一器材累计数量 <= availableStock
```

锁定器材行会把同一器材的并发下单校验串行化；不同器材仍可并行。

### 4.3 人员独占

摄影师、化妆师在目标时段存在任意 `BOOKED/ACTIVE` 重叠档期时拒绝新订单。人员行锁把同一人员的并发预约串行化。

### 4.4 事务边界

`createOrder` 在同一事务内完成：

1. 时间校验。
2. 资源规范化和稳定顺序加锁。
3. 容量/冲突校验。
4. 金额与快照计算。
5. 订单主表插入。
6. 订单明细批量插入。
7. 每条明细对应档期插入。

失败注入测试在第二条档期创建时抛出异常，验证 `order`、`order_item`、`schedule` 三表均无残留。

### 4.5 订单状态操作

所有人工状态操作：

```sql
SELECT * FROM `order` WHERE id = ? FOR UPDATE
UPDATE `order`
SET status = ?, updated_at = CURRENT_TIMESTAMP
WHERE id = ? AND status = ?
```

如果条件更新影响行数为 `0`，返回 409“订单状态已变更，请刷新后重试”。事务回滚会同时撤销档期状态变化。

定时任务先查询候选订单 ID，再逐单 `FOR UPDATE` 重新读取并检查当前状态，避免与人工取消、审批或归还竞争。

## 5. 订单状态转换规则

当前数据库状态枚举保持不变：`PENDING`、`PAID`、`RENTING`、`COMPLETED`、`CANCELLED`、`OVERDUE`。

允许转换：

| 入口 | 允许前状态 | 目标状态 | 附加动作 |
| --- | --- | --- | --- |
| 用户取消 | `PENDING` | `CANCELLED` | 活动档期转 `CANCELLED` |
| 管理员审批 | `PENDING` | `PAID` | 无档期变更 |
| 管理员拒绝 | `PENDING` | `CANCELLED` | 活动档期转 `CANCELLED` |
| 定时任务开始 | `PAID` | `RENTING` | `BOOKED` 档期转 `ACTIVE` |
| 定时任务逾期开始 | `PAID` | `OVERDUE` | `BOOKED` 档期转 `ACTIVE` |
| 定时任务逾期 | `RENTING` | `OVERDUE` | 无档期变更 |
| 用户归还 | `RENTING` 或 `OVERDUE` | `COMPLETED` | 活动档期转 `COMPLETED` |

禁止：

- `PAID/RENTING/OVERDUE/COMPLETED/CANCELLED` 再次审批或拒绝。
- `PAID` 由用户取消。
- `PENDING/PAID/COMPLETED/CANCELLED` 直接归还。
- 终态重复取消或重复归还。
- 定时任务覆盖已经变化的人工操作结果。

## 6. 预约时间校验

- `startTime` 必须早于 `endTime`。
- `startTime` 必须晚于 `Clock` 返回的业务当前时间。
- 业务时区由 `APP_TIME_ZONE` 配置，默认 `Asia/Shanghai`。
- 测试使用固定 `Clock` 时间 `2030-01-01 08:00`，不依赖测试运行时真实时钟。
- `schedule` 起止时间仍使用 MySQL `DATETIME`，应用和 JDBC 统一按 `Asia/Shanghai` 解释。
- 时间重叠沿用半开区间：`start_time < 目标 end AND end_time > 目标 start`。

## 7. 人员删除保护

### 7.1 数据结构

`V3` 为人员表增加：

```sql
ALTER TABLE photographer
    ADD COLUMN deleted TINYINT NOT NULL DEFAULT 0,
    ADD INDEX idx_photographer_deleted_status (deleted, status);

ALTER TABLE makeup_artist
    ADD COLUMN deleted TINYINT NOT NULL DEFAULT 0,
    ADD INDEX idx_makeup_artist_deleted_status (deleted, status);
```

Entity 使用 MyBatis-Plus `@TableLogic`，常规查询自动过滤 `deleted = 1`。

### 7.2 删除规则

- 删除前锁定人员行。
- 统计该人员所有 `BOOKED/ACTIVE` 档期；存在时返回 409。
- 没有有效档期时执行逻辑删除，不物理删除主表行。
- 公开列表、后台列表和 `getById` 不返回逻辑删除人员。
- 历史订单详情只读取 `order_item` 快照，不按人员主表重新拼接名称、价格或押金。
- 普通用户和匿名用户不能调用 `/api/admin/photographers/**`、`/api/admin/makeup-artists/**` 删除接口。

## 8. 收入统计口径

当前可用金额字段：

- `total_amount`：订单租金总额。
- `discount_amount`：订单优惠金额。
- `deposit_amount`：可退押金。
- `actual_amount`：下单时计算的租金加押金，不等于已核实现金收入。

Phase 4 收入趋势口径：

```sql
SUM(total_amount - COALESCE(discount_amount, 0))
WHERE status = 'COMPLETED'
  AND created_at >= DATE_SUB(NOW(), INTERVAL ? DAY)
```

因此：

- 只统计已完成订单。
- 不统计 `PENDING`、`PAID`、`RENTING`、`OVERDUE`、`CANCELLED`。
- 排除可退押金。
- 排除优惠金额。
- 仍按订单 `created_at` 归入近 7 天，而不是付款或退款发生日。

该指标应称为“已完成订单租金应计收入”，不是经支付流水核实的实际现金收入。

## 9. 自动化测试结果

### 9.1 后端完整回归

```powershell
cd backend
mvn -B clean test
```

实际结果：

- `Tests run: 68`
- `Failures: 0`
- `Errors: 0`
- `Skipped: 19`
- `BUILD SUCCESS`

19 个 Skip 是未设置独立数据库环境变量时禁用的 Phase 2/3/4 数据库测试。

### 9.2 Phase 4 数据库专项

环境：

- MySQL：`9.6.0`
- Schema：`photography_rental_phase4_test_20261208_01`
- Flyway：`V1` -> `V2` -> `V3`，三条迁移均为 `success=1`
- `photographer.deleted`、`makeup_artist.deleted`：默认值 `0`

执行：

```powershell
cd backend
$env:PHASE4_DB_TEST = "true"
$env:PHASE4_TEST_DB_URL = "jdbc:mysql://127.0.0.1:3306/photography_rental_phase4_test_20261208_01?..."
$env:PHASE4_TEST_DB_USERNAME = "root"
$env:PHASE4_TEST_DB_PASSWORD = "..."
mvn -B "-Dtest=Phase4BusinessIntegrationTest,Phase4OrderRollbackIntegrationTest" test
```

实际结果：

- `Tests run: 13`
- `Failures: 0`
- `Errors: 0`
- `Skipped: 0`
- `BUILD SUCCESS`

覆盖内容：

- 两个用户同时抢最后一件库存，只有一个成功，另一个 409。
- 两个用户同时预约同一摄影师同一时段，只有一个成功，另一个 409。
- 多资源订单以相反请求顺序并发提交，两个订单均成功。
- 并发取消与审批只有一个成功，另一个 409，订单和档期状态一致。
- `PAID` 订单用户取消被拒绝，没有退款流程时不改变订单和档期。
- 重复取消、重复审批被拒绝。
- 过去开始时间和非法结束时间在写库前被拒绝。
- 有活动档期的人员删除被拒绝；无引用人员逻辑删除并从查询隐藏。
- 逻辑删除人员后历史订单快照仍可读取。
- 已完成订单租金 100、优惠 10、押金 999 时，收入趋势增加 90。
- 第二条例行档期写入失败后，订单、明细和档期全部回滚。

限制：本机实际数据库为 MySQL `9.6.0`。项目 CI 目标 MySQL `8.0` 已配置，但尚未推送远端，因此 MySQL 8.0 CI 结果未执行。

### 9.3 前端

```powershell
cd frontend
npm test
npm run build
```

实际结果：

- `npm test`：8/8 通过，0 失败。
- 订单规则测试覆盖用户取消仅 `PENDING`、归还仅 `RENTING/OVERDUE`、管理员审批仅 `PENDING`。
- 错误处理测试覆盖 401/403/409/500 消息、认证请求识别和重复提示抑制。
- `npm run build`：成功。
- 既有构建告警仍存在：主包约 `764.39 kB`，图表包约 `1,122.45 kB`。

本阶段未新增 Playwright/E2E 依赖，也未声称浏览器端到端测试已通过。

### 9.4 代码检查

```powershell
git diff --check
```

实际结果：无空白错误。命令仅输出工作区文件未来由 Git 接触时 LF 将替换为 CRLF 的提示。

## 10. 数据库结构变化

- 新增迁移：`backend/src/main/resources/db/schema/V3__personnel_soft_delete.sql`。
- `photographer`、`makeup_artist` 新增 `deleted TINYINT NOT NULL DEFAULT 0`。
- 分别新增 `idx_photographer_deleted_status`、`idx_makeup_artist_deleted_status`。
- 未修改 `V1__initial_schema.sql`、`V2__resource_booking.sql`。
- 未新增支付、退款或归还流水表。
- 当前本机业务库 `photography_rental` 尚未应用 `V3`；部署新代码前必须备份、预检并受控迁移。

## 11. 修改文件及作用

### 后端主代码

| 文件 | 作用 |
| --- | --- |
| `backend/src/main/java/com/photography/rental/common/OrderStatusRules.java` | 集中定义取消、审批、拒绝、开始、逾期和归还状态规则。 |
| `backend/src/main/java/com/photography/rental/config/BusinessTimeConfig.java` | 提供可注入业务时区 `Clock`。 |
| `backend/src/main/java/com/photography/rental/service/OrderService.java` | 稳定资源锁顺序、过去时间校验、状态行锁/条件更新和定时任务复核。 |
| `backend/src/main/java/com/photography/rental/service/ScheduleService.java` | 档期条件更新，保持取消/完成/激活状态一致性。 |
| `backend/src/main/java/com/photography/rental/service/PhotographerService.java` | 摄影师活动档期删除保护和逻辑删除。 |
| `backend/src/main/java/com/photography/rental/service/MakeupArtistService.java` | 化妆师活动档期删除保护和逻辑删除。 |
| `backend/src/main/java/com/photography/rental/mapper/OrderMapper.java` | 订单行锁、条件状态更新和租金应计收入 SQL。 |
| `backend/src/main/java/com/photography/rental/mapper/ScheduleMapper.java` | 人员活动档期计数和档期条件状态更新。 |
| `backend/src/main/java/com/photography/rental/mapper/PhotographerMapper.java` | 摄影师行锁查询。 |
| `backend/src/main/java/com/photography/rental/mapper/MakeupArtistMapper.java` | 化妆师行锁查询。 |
| `backend/src/main/java/com/photography/rental/entity/Photographer.java` | 增加 `@TableLogic deleted` 映射。 |
| `backend/src/main/java/com/photography/rental/entity/MakeupArtist.java` | 增加 `@TableLogic deleted` 映射。 |
| `backend/src/main/resources/application.yml` | 增加业务时区和 MyBatis-Plus 逻辑删除配置。 |
| `backend/src/main/resources/db/schema/V3__personnel_soft_delete.sql` | 新增人员逻辑删除字段和索引。 |

### 后端测试

| 文件 | 作用 |
| --- | --- |
| `backend/src/test/java/com/photography/rental/common/OrderStatusRulesTest.java` | 状态规则单元测试。 |
| `backend/src/test/java/com/photography/rental/config/Phase4AdminDeletionSecurityTest.java` | 人员删除接口鉴权测试。 |
| `backend/src/test/java/com/photography/rental/db/Phase4BusinessIntegrationTest.java` | 真实 MySQL 并发、状态、时间、人员删除和收入专项测试。 |
| `backend/src/test/java/com/photography/rental/db/Phase4OrderRollbackIntegrationTest.java` | 独立 MySQL 事务失败回滚专项测试。 |
| `backend/src/test/java/com/photography/rental/db/DatabaseMigrationIntegrationTest.java` | 迁移断言更新到 `V1/V2/V3` 和人员逻辑删除字段。 |

### 前端

| 文件 | 作用 |
| --- | --- |
| `frontend/src/utils/orderRules.js` | 用户取消、归还和管理员审批入口共享规则。 |
| `frontend/src/utils/orderRules.test.js` | 前端状态入口规则测试。 |
| `frontend/src/views/Orders.vue` | 使用共享取消/归还规则，确认框和后端失败统一处理，成功后刷新。 |
| `frontend/src/views/admin/OrderManage.vue` | 使用共享审批规则，展示审批/拒绝失败信息，成功后刷新。 |
| `frontend/src/views/admin/Charts.vue` | 图表标题明确为租金应计收入且不含押金。 |

### 文档

| 文件 | 作用 |
| --- | --- |
| `README.md` | 更新 Phase 4 规则、V3、测试命令、统计口径和已知限制。 |
| `docs/DEVELOPMENT_BASELINE.md` | 追加 Phase 4 状态并修正当前有效业务规则。 |
| `docs/DATABASE_MIGRATION_GUIDE.md` | 增加 V3、Phase 4 测试 schema 和受控迁移说明。 |
| `docs/PHASE_4_CHANGELOG.md` | 本记录。 |

## 12. 尚未解决的问题

1. 没有独立支付流水、退款流水和押金退还记录，`PAID` 仍然只是审批状态，不能视为已核实收款。
2. 收入趋势仍是按订单创建时间归类的租金应计额，不是按收款/退款日期核算的真实现金收入。
3. MySQL 8.0 CI 已配置但尚未推送运行，当前只有本机 MySQL 9.6.0 数据库专项结果。
4. Phase 4 前端验证是规则测试、错误提取测试和构建；尚未把 Playwright/E2E 纳入项目依赖和 CI。
5. 上传文件落盘与数据库关联仍不在同一事务，数据库失败时可能留下孤儿文件。
6. 稳定锁顺序已消除本阶段可识别的反序锁风险，但没有增加自动死锁重试；极端并发下数据库仍可能因其他业务原因返回死锁错误。
7. 业务库尚未应用 V3，部署前必须执行受控迁移，否则人员 Mapper 查询会因缺少 `deleted` 字段失败。

## 13. 后续支付流水/退款模型建议

本阶段不实施支付系统。建议 Phase 5 或后续阶段单独设计：

### 13.1 支付流水

新增 `payment_record`：

- `id`
- `order_id`
- `payment_no`
- `channel`
- `amount`
- `currency`
- `status`：`PENDING/SUCCEEDED/FAILED/REFUNDED/PARTIAL_REFUNDED`
- `paid_at`
- `provider_transaction_id`
- `created_at`
- `updated_at`

一笔订单可有多条支付尝试，但实际收入只统计成功流水。

### 13.2 退款流水

新增 `refund_record`：

- `id`
- `payment_record_id`
- `refund_no`
- `amount`
- `reason`
- `status`：`PENDING/SUCCEEDED/FAILED`
- `refunded_at`
- `provider_refund_id`
- `operator_user_id`
- `created_at`

### 13.3 押金

建议将押金独立为 `deposit_record` 或至少在金额口径中区分：

- 押金收取金额。
- 押金已退金额。
- 押金扣减金额。
- 押金未退金额。

营业收入应按成功租金支付减成功租金退款统计，不得把押金收取额直接计入营业收入。

### 13.4 状态与取消规则

接入支付和退款后，可新增明确规则：

- 未支付订单可取消。
- 已支付未开始订单是否可取消由退款能力和业务政策决定。
- 取消动作应与退款流水状态绑定，未完成退款不能伪装为已退款。
- 退款失败应保留订单、支付和退款记录用于审计。

## 14. Phase 5 建议

建议进入 Phase 5，但优先处理：

1. 受控应用 V3 到目标环境，并验证已有历史数据兼容。
2. 推送并观察 MySQL 8.0 CI，包括 Phase 4 并发和回滚集成测试。
3. 设计支付、退款和押金流水模型，避免继续从订单状态反推金额。
4. 将关键订单流程加入正式前端 E2E/组件测试。
5. 处理上传文件补偿和生产数据库/日志配置风险。
