# Phase 3 订单详情完整闭环变更记录

日期：2026-12-08（Asia/Shanghai）

范围：完成 `P0-03`，为用户和管理员增加订单详情查询、历史快照展示、详情页面、权限测试和独立数据库集成测试。本阶段未修改订单状态流转规则，未新增支付或退款功能，未自动提交、推送或重置 Git。

## 1. 完成情况

- 新增用户端订单详情接口 `GET /api/orders/{id}`。
- 新增管理员订单详情接口 `GET /api/admin/orders/{id}`。
- 用户详情在后端校验订单归属，普通用户不能查看他人订单。
- 管理员详情包含用户安全摘要，普通用户访问管理端详情返回 403。
- 详情明细只读取 `order_item` 历史快照，不按明细查询当前器材或人员主表。
- 用户订单列表和管理员订单列表均增加详情入口。
- 新增可刷新、可直接访问的用户和管理员订单详情路由。
- 新增独立 Phase 3 测试 schema，只执行 `V1`、`V2`，未复用包含 `V100` 的 Phase 2 schema。
- 未新增数据库字段或迁移文件，未修改已发布的 `V1`、`V2`。

## 2. 修改文件及作用

### 后端主代码

| 文件 | 作用 |
| --- | --- |
| `backend/src/main/java/com/photography/rental/dto/OrderDetailResponse.java` | 订单详情 DTO，包含订单基本信息和明细列表。 |
| `backend/src/main/java/com/photography/rental/dto/OrderItemDetailResponse.java` | 订单明细历史快照 DTO。 |
| `backend/src/main/java/com/photography/rental/dto/OrderUserSummary.java` | 管理员详情可见的用户安全摘要，不包含密码。 |
| `backend/src/main/java/com/photography/rental/service/OrderDetailService.java` | 订单详情只读服务、归属校验、管理员摘要和历史快照映射。 |
| `backend/src/main/java/com/photography/rental/controller/OrderController.java` | 新增用户订单详情接口。 |
| `backend/src/main/java/com/photography/rental/controller/AdminController.java` | 新增管理员订单详情接口。 |

### 后端测试

| 文件 | 作用 |
| --- | --- |
| `backend/src/test/java/com/photography/rental/service/OrderDetailServiceTest.java` | 覆盖本人订单、他人订单、管理员任意订单、404、快照明细和单次批量明细查询。 |
| `backend/src/test/java/com/photography/rental/controller/OrderDetailControllerSecurityTest.java` | 覆盖匿名 401、普通用户管理端 403、管理员详情 200、用户详情 200 和订单不存在 404。 |
| `backend/src/test/java/com/photography/rental/db/OrderDetailDatabaseIntegrationTest.java` | 独立 schema 验证 `V1/V2` 迁移历史、明细快照不随主数据变化、管理员用户摘要。 |
| `backend/src/test/java/com/photography/rental/config/SecurityIntegrationTest.java` | 补充新的 `OrderDetailService` Mock，保持既有安全测试可编译运行。 |

### 前端

| 文件 | 作用 |
| --- | --- |
| `frontend/src/api/index.js` | 增加用户与管理员订单详情 API 封装。 |
| `frontend/src/router/index.js` | 增加 `/orders/:id`、`/admin/orders/:id` 路由和登录守卫。 |
| `frontend/src/views/OrderDetail.vue` | 用户与管理员共用的订单详情页面，支持加载、失败、404、刷新和响应式描述布局。 |
| `frontend/src/views/Orders.vue` | 用户订单列表增加详情入口，保留既有取消和归还操作。 |
| `frontend/src/views/admin/OrderManage.vue` | 管理员订单列表增加详情入口，保留既有审批和拒绝操作。 |

### 文档

| 文件 | 作用 |
| --- | --- |
| `docs/PHASE_2_CHANGELOG.md` | 修正 MySQL 8.0 CI 表述：已配置但未推送，当前没有运行记录，不能声称 CI 验证通过。 |
| `docs/DEVELOPMENT_BASELINE.md` | 标记 Phase 3 和 `P0-03` 状态，更新订单详情、CI 和后续风险。 |
| `README.md` | 更新订单详情功能、API、权限、测试说明和已知限制。 |
| `docs/DATABASE_MIGRATION_GUIDE.md` | 增加 Phase 3 独立测试 schema 和测试命令，明确禁止复用含 `V100` 的 Phase 2 库。 |
| `docs/PHASE_3_CHANGELOG.md` | 本阶段交付记录。 |

## 3. 新增和修改的 API

| 接口 | 权限 | 说明 |
| --- | --- | --- |
| `GET /api/orders/{id}` | 登录用户 | 只允许查看自己的订单；他人订单返回 403，不存在返回 404。 |
| `GET /api/admin/orders/{id}` | ADMIN | 可查看任意用户订单；未登录返回 401，普通用户返回 403。 |

## 4. DTO 数据结构

`OrderDetailResponse`：

- `id`、`orderNo`、`userId`
- `user`：仅管理员接口填充
- `createdAt`、`updatedAt`
- `status`、`paymentStatus`、`returnStatus`
- `totalAmount`、`depositAmount`、`discountAmount`、`actualAmount`
- `startTime`、`endTime`、`rentalDays`
- `remark`
- `items`

`OrderItemDetailResponse`：

- `id`、`resourceType`、`resourceId`
- `resourceNameSnapshot`
- `equipmentId`、`equipmentNameSnapshot`
- `dailyPriceSnapshot`
- `quantity`
- `depositSnapshot`
- `subtotal`

`OrderUserSummary`：

- `id`、`username`、`realName`、`phone`、`email`、`role`、`status`

说明：

- `paymentStatus` 根据订单状态派生：`PENDING -> UNPAID`，`PAID/RENTING/COMPLETED/OVERDUE -> PAID`，`CANCELLED -> UNKNOWN`。
- `returnStatus` 根据订单状态派生：`COMPLETED -> RETURNED`，`RENTING/OVERDUE -> NOT_RETURNED`，其他为 `NOT_APPLICABLE`。
- 当前数据库没有独立支付流水和归还状态字段，取消订单无法还原取消前是否已支付。

## 5. 用户端功能

- `/orders` 列表增加详情按钮。
- `/orders/:id` 展示订单编号、状态、金额、租赁时间、租赁天数、备注和明细。
- 明细列展示资源类型、下单名称快照、资源 ID、日单价快照、数量、押金快照和小计。
- 订单不存在、请求失败时有明确提示和重新加载按钮。
- 页面刷新和直接访问详情 URL 正常。

## 6. 管理端功能

- `/admin/orders` 列表增加详情按钮。
- `/admin/orders/:id` 展示与用户端相同的订单主体和明细。
- 额外展示用户名、真实姓名、角色、手机号、邮箱和账号状态。
- 不新增审批状态，不改变现有审批和拒绝规则。

## 7. 权限与安全验证

- 用户详情由后端校验 `order.userId == currentUserId`，不是仅依赖前端隐藏入口。
- 他人订单返回 HTTP 403。
- 未登录访问订单详情返回 HTTP 401。
- 普通用户访问 `/api/admin/orders/{id}` 返回 HTTP 403。
- 管理员详情接口返回的用户摘要不包含密码。

## 8. 数据库变更

- 无生产数据库结构变更。
- 未修改 `V1__initial_schema.sql`、`V2__resource_booking.sql`。
- 现有 `order_item` 快照字段满足 Phase 3：
  - `resource_type`
  - `resource_id`
  - `resource_name`
  - `equipment_id`
  - `equipment_name`
  - `daily_price`
  - `deposit`
  - `quantity`
  - `subtotal`
- 新建独立测试 schema：`photography_rental_phase3_test_20261208_01`。
- 该 schema 的 Flyway 历史仅包含 `V1`、`V2`，不含 `V100`。
- Phase 3 测试未连接业务库 `photography_rental`，未复用 `photography_rental_phase2_test_20261208_01`。

## 9. 自动化测试结果

后端完整回归：

```powershell
cd backend
mvn -B clean test
```

结果：`Tests run: 50, Failures: 0, Errors: 0, Skipped: 6`，`BUILD SUCCESS`。

说明：6 个 Skip 是未设置独立数据库环境时禁用的 4 个 Phase 2 数据库测试和 2 个 Phase 3 数据库测试。

Phase 3 数据库专项测试：

```powershell
$env:PHASE3_DB_TEST = "true"
$env:PHASE3_TEST_DB_URL = "jdbc:mysql://127.0.0.1:3306/photography_rental_phase3_test_20261208_01?..."
mvn -B -Dtest=OrderDetailDatabaseIntegrationTest test
```

结果：`Tests run: 2, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。

订单详情安全/服务专项组合测试：

```powershell
mvn -B "-Dtest=OrderDetailServiceTest,OrderDetailControllerSecurityTest,SecurityIntegrationTest" test
```

结果：`Tests run: 19, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。

## 10. 前端验证结果

```powershell
cd frontend
npm test
```

结果：5 个 Node 测试通过，0 失败。

```powershell
npm run build
```

结果：生产构建成功；仍有既有大 chunk 告警，主包约 764 kB，图表包约 1,122 kB。

浏览器验证（本机 Edge + Playwright，拦截 API 响应，不连接业务库）：

- 用户 `/orders/11` 正常展示订单和历史快照明细，刷新后仍正常。
- 管理员 `/admin/orders/11` 正常展示用户信息和快照明细。
- `/orders/999` 返回 404 时展示“订单不存在”提示。
- 390px 移动端详情内容无横向溢出；共享顶部导航仍有既有窄屏换行挤压问题，本阶段未重构 Layout。

## 11. 尚未解决的问题

1. 支付状态和归还状态仍是订单状态派生字段，数据库没有独立支付流水、退款和归还状态记录。
2. `CANCELLED` 订单无法判断取消前是否已支付或是否产生退款。
3. Phase 3 浏览器验证脚本只作为本次本地验证执行，尚未将 Playwright 作为项目依赖和 CI 套件。
4. 共享顶部导航在极窄屏下仍有既有响应式布局问题。
5. 订单并发、库存冲突和完整状态流转测试仍属于后续阶段。

## 12. Phase 4 建议

建议进入 Phase 4，但优先顺序应为：

1. 订单并发/库存冲突与状态流转集成测试。
2. 独立支付与退款记录设计，避免继续从订单状态反推支付结果。
3. 人员在有效档期下的删除保护。
4. 管理员用户管理与账号状态操作闭环。
5. 前端组件/E2E 测试正式接入 CI。
