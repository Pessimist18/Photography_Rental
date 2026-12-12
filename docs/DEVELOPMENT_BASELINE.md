# 摄影装备租赁管理系统开发前基线

审计日期：2026-12-08（Asia/Shanghai）

审计范围：当前工作区源码、配置、文档、SQL、测试、Git 状态、GitHub Actions CI，以及本机只读 MySQL 元数据。审计以实际源码和实际数据库为准。

审计约束：本阶段未修改任何业务代码、未执行数据库写操作、未启动会触发定时任务的 Spring Boot 进程。仅执行构建、单元测试、只读数据库查询，并新增本报告。

## 1. 结论摘要

项目已经具备较完整的课程/毕设型全栈结构：JWT 认证、角色权限、器材租赁、人员预约、订单事务、库存容量校验、档期占用、订单详情、历史快照、管理端 CRUD、维保和图表均已落地。Phase 1 的注册/错误契约/SPA 路由、Phase 2 的 Flyway 基线、Phase 3 的订单详情闭环和 Phase 4 的核心业务并发与正确性加固已完成。

当前仍需关注的主要风险是：

1. GitHub Actions 的 MySQL 8.0 迁移任务已配置但尚未推送远端，没有实际 CI 运行记录。
2. 订单并发锁顺序、库存冲突、预约冲突、回滚和状态竞争已在独立 MySQL schema 上通过真实并发集成测试；MySQL 8.0 CI 仍未实际运行。
3. 默认数据库口令和默认 SQL stdout 日志仍有部署风险。
4. 人员删除保护与收入统计口径已在 Phase 4 修复；上传文件补偿仍待后续处理。
5. 前端仍以构建和 Node 工具测试为主，尚未接入项目内的 Vitest/Playwright 回归套件。

### 1.1 Phase 1 修复状态（2026-12-08）

Phase 1 已处理与本轮 P0 质量修复直接相关的以下问题：

- `P0-02 注册接口缺少服务端参数校验`：已通过 `RegisterRequest`、Bean Validation、Service 二次校验和默认 `USER` 角色修复。
- `P0-04 生产静态托管缺少 SPA fallback`：已通过 `SpaFallbackFilter`、静态资源映射和 Security 路径分层修复。
- `P1-02 业务错误 HTTP 状态码与安全错误契约不一致`：已统一全局异常、认证失败和无权限响应为 JSON，并返回匹配 HTTP 状态码。
- `P1-03 核心业务没有自动化测试`：Phase 4 后已具备注册、JWT、安全权限、迁移、订单详情、真实数据库并发、回滚和状态流转测试；MySQL 8.0 CI 仍需推送后实际运行确认。

Phase 1 后原始 P0 中仍待处理的是 `P0-03`；该项已在 Phase 3 完成订单详情 API、用户管理员详情页面和历史快照展示。

### 1.2 Phase 2 数据库基线状态（2026-12-08）

`P0-01` 与 `P2-02` 已完成工程改造：

- 新增完整 Flyway 版本链：`V1__initial_schema.sql` 建立基础表，`V2__resource_booking.sql` 增加多态资源字段和人员表。
- 使用 Flyway `13.13.0` Maven 插件，明确 MySQL 支持模块和驱动版本，禁止 clean 与自动 baseline。
- 原 `20261208_resource_booking.sql` 内容整理为 `V2`，但删除了自动重置 `equipment.available_stock` 的数据写入；旧库存容量语义调整改为迁移前审计和人工确认事项。
- 原人员种子整理为可选 `V100__personnel_demo_seed.sql`，不进入默认迁移路径。
- 在独立 schema 上完成空库初始化和重复执行验证，11 张业务表、关键字段、索引、外键与当前实际库一致。
- 后端集成测试已通过真实 MyBatis Mapper 查询验证初始化后的数据库。

详细版本、现有库接入、备份恢复和测试命令见 `docs/DATABASE_MIGRATION_GUIDE.md`。

### 1.3 Phase 3 订单详情状态（2026-12-08）

`P0-03` 已完成：

- 用户端 `GET /api/orders/{id}` 和管理端 `GET /api/admin/orders/{id}` 已提供订单详情查询。
- 用户接口在后端校验订单归属，用户只能查看自己的订单；管理员接口要求 `ADMIN` 角色。
- 详情 DTO 使用 `order` 主表和 `order_item` 历史快照字段，不从器材或人员主表覆盖历史名称、单价和押金。
- 用户订单列表和管理员订单列表均增加详情入口，详情路由可直接访问和刷新。
- 新增独立 Phase 3 测试 schema `photography_rental_phase3_test_20261208_01`，只执行 `V1`、`V2`，未复用包含 `V100` 的 Phase 2 schema。
- 本阶段未新增数据库表或字段，未修改已发布的 `V1`、`V2`。

### 1.4 Phase 4 核心业务正确性与并发安全状态（2026-12-08）

Phase 4 已处理订单、库存、预约、人员删除、收入统计和前后端状态规则中的核心风险：

- 下单时按 `EQUIPMENT -> PHOTOGRAPHER -> MAKEUP_ARTIST`、类型内资源 ID 升序锁定资源行，避免多资源请求因参数顺序不同形成反序锁。
- 器材库存仍采用时段容量语义：锁定器材行后汇总 `BOOKED/ACTIVE` 档期数量，保证两个并发请求不能同时租走最后一件库存。
- 摄影师、化妆师仍采用独占预约语义：锁定人员行后检查重叠时段，避免同一人员被并发重复预约。
- 订单创建、明细和档期写入保持同一事务；新增注入式失败测试证明第二条档期失败时，订单、明细和已写入档期全部回滚。
- 订单状态操作统一通过 `OrderStatusRules` 和后端条件更新保护，重复审批、重复取消、非法归还和并发状态覆盖会被拒绝。
- 当前项目没有支付流水和退款流程，因此用户取消只允许 `PENDING`；不得由用户直接取消 `PAID` 订单。
- 服务端使用可注入 `Clock` 和 `APP_TIME_ZONE` 校验预约开始时间必须晚于当前时间，结束时间必须晚于开始时间。
- 摄影师、化妆师删除改为逻辑删除；存在 `BOOKED/ACTIVE` 档期时拒绝删除，历史订单详情继续读取 `order_item` 快照。
- 收入趋势改为已完成订单的租金应计额 `total_amount - discount_amount`，排除可退押金；它仍不是经支付/退款流水核对的实际现金收入。
- 新增 `V3__personnel_soft_delete.sql`，为 `photographer`、`makeup_artist` 增加 `deleted` 逻辑删除字段和索引；`V1`、`V2` 未修改。
- Phase 4 独立数据库专项测试使用 MySQL `9.6.0` 和 schema `photography_rental_phase4_test_20261208_01`，真实执行并发线程、回滚、状态竞争、人员删除和收入口径测试。

重要部署状态：当前本机业务库 `photography_rental` 仍只有 `V1`、`V2` 结构，尚未应用 `V3`。部署本阶段代码前必须先备份、预检并在受控环境执行 `V3` 迁移；不得自动对业务库执行迁移。

## 2. 项目架构

### 2.1 运行形态

| 层次 | 当前实现 |
| --- | --- |
| 后端 | 单模块 Spring Boot 3.2.5 应用，REST API，默认端口 8080 |
| 前端 | Vue 3 + Vite SPA，开发端口 5173，`/api` 与 `/uploads` 由 Vite 代理到后端 |
| 数据库 | 外部 MySQL，配置默认库名 `photography_rental` |
| 缓存 | 已引入 Redis 依赖和 `RedisTemplate` 配置，但业务代码未使用 |
| 静态部署 | 后端静态托管前端构建产物，并通过 SPA fallback 支持 history 路由直达 |
| CI | 工作流已配置后端测试、MySQL 8.0 迁移验证和前端构建；改动尚未推送远端，当前没有实际 CI 运行记录 |

### 2.2 后端模块

| 包 | 职责 |
| --- | --- |
| `common` | 统一响应、业务异常、全局异常处理、JWT、安全上下文、分页、图片校验、资源类型 |
| `config` | Spring Security、CORS、Web 静态资源、MyBatis-Plus、Redis、审计字段填充 |
| `controller` | 认证、用户、分类、器材、摄影师、化妆师、订单、后台、维保、上传接口 |
| `dto` | 登录请求/响应、订单创建请求、订单详情与历史快照明细 |
| `entity` | 用户、器材、订单、订单明细、档期、人员、维保等 MyBatis-Plus 实体 |
| `mapper` | BaseMapper 与少量自定义 SQL，包括行锁、档期冲突、热门器材、图表统计 |
| `service` | 用户认证、订单事务、订单详情快照查询、档期校验、器材、人员、维保、上传 |

### 2.3 前端模块

| 模块 | 当前页面/职责 |
| --- | --- |
| 公共端 | 首页、登录注册、器材浏览、器材详情、摄影师/化妆师列表与详情、我的订单、订单详情 |
| 管理端 | 数据看板、器材管理、摄影师管理、化妆师管理、订单管理、订单详情、数据图表、维保管理 |
| API | Axios 统一 `/api` 前缀、JWT Header、响应拦截和登录失效处理 |
| 路由 | `createWebHistory()`，全部业务页面懒加载，管理员页面有前端角色守卫 |
| Pinia | 保存 token、userId、role、username、realName，并持久化到 `localStorage` |

## 3. 技术栈与本地环境

| 组件 | 项目版本/当前值 | 检查结果 |
| --- | --- | --- |
| Java | 17 | 本机 `17.0.12`，匹配 `pom.xml` |
| Maven | 未固定 Wrapper | 本机 `3.8.1` |
| Spring Boot | 3.2.5 | 与 `backend/pom.xml` 一致 |
| Spring Security | Spring Boot 管理版本 | 使用无状态 JWT 过滤器链 |
| JWT | JJWT 0.12.3 | `JwtUtils` 使用 HMAC 签名 |
| MyBatis-Plus | 3.5.5 | 分页与自定义 SQL 均可用 |
| MySQL | 目标文档为 8.0+ | 本机数据库实际为 `9.6.0` |
| Node.js | 未固定 `.nvmrc` | 本机 `v24.16.0`，CI 使用 Node 22 |
| npm | 未固定 | 本机 `11.13.0` |
| Vue | 3.5.x | `package.json` 约为 `^3.5.40` |
| Vite | 8.x | 本机构建使用 `8.2.1` |
| Pinia | 4.x | 已接入 |
| Element Plus | 2.x | 已接入 |
| ECharts | 6.x | 管理端图表页使用 |

## 4. 数据库结构

### 4.1 连接配置

| 配置项 | 当前值/位置 |
| --- | --- |
| JDBC URL | `jdbc:mysql://localhost:3306/photography_rental?...serverTimezone=Asia/Shanghai` |
| 用户名默认值 | `root` |
| 密码默认值 | `123456`，位于 `backend/src/main/resources/application.yml:8` |
| Redis | `localhost:6379`，当前业务未使用 |
| 前端托管目录 | `../frontend/dist/` |
| 上传目录 | `../uploads/` |

本机 `127.0.0.1:3306` 可连接，使用默认配置可只读访问 `photography_rental`。当前库包含 10 张业务表和 1 张系统配置表。

### 4.2 当前库表与数据量

| 表 | 当前行数 | 说明 |
| --- | ---: | --- |
| `user` | 3 | 用户、角色、状态 |
| `category` | 6 | 器材分类 |
| `equipment` | 8 | 器材、库存、价格、状态、图片 JSON |
| `equipment_image` | 4 | 器材图片明细 |
| `order` | 18 | 订单主表 |
| `order_item` | 21 | 订单资源明细与价格快照 |
| `schedule` | 21 | 器材/人员档期占用 |
| `photographer` | 2 | 摄影师 |
| `makeup_artist` | 3 | 化妆师 |
| `maintenance_record` | 1 | 维保记录 |
| `sys_config` | 未纳入本次业务审计 | 当前 Java 代码未读取该表 |

### 4.3 核心字段与关系

| 表 | 关键字段 | 关系 |
| --- | --- | --- |
| `user` | `username`、`password`、`role`、`status` | 订单、维保创建人引用用户 |
| `category` | `name`、`icon`、`sort` | `equipment.category_id -> category.id` |
| `equipment` | `stock`、`available_stock`、`daily_price`、`deposit`、`status`、`images` | `order_item.equipment_id`、`schedule.equipment_id` 引用 |
| `order` | `order_no`、`user_id`、金额、状态、起止时间 | 一对多 `order_item`，一对多 `schedule` |
| `order_item` | `resource_type`、`resource_id`、`resource_name`、`quantity`、`subtotal` | `order_id -> order.id`，旧器材字段保留兼容 |
| `schedule` | `resource_type`、`resource_id`、`quantity`、`order_id`、起止时间、状态 | 通过 `order_id` 归属订单，但未直接关联 `order_item.id` |
| `photographer` / `makeup_artist` | `daily_price`、`deposit`、`status` | 通过多态 `resource_type + resource_id` 被订单和档期引用 |
| `maintenance_record` | `equipment_id`、`type`、`cost`、`status`、`created_by` | 引用器材和用户 |

`resource_type + resource_id` 是多态引用，没有数据库外键约束。Phase 4 后人员删除使用逻辑删除，历史订单仍依赖 `order_item` 中的 `resource_name` 等快照字段展示，不依赖人员主表继续存在可查询行。

### 4.4 SQL 初始化能力

Phase 2 后，仓库迁移入口为：

- `backend/src/main/resources/db/schema/V1__initial_schema.sql`
- `backend/src/main/resources/db/schema/V2__resource_booking.sql`
- `backend/src/main/resources/db/schema/V3__personnel_soft_delete.sql`
- `backend/src/main/resources/db/demo/V100__personnel_demo_seed.sql`（可选）

`V1` 覆盖原有基础表，`V2` 建立 `resource_type + resource_id` 多态资源模型并创建摄影师、化妆师表，`V3` 为人员表增加逻辑删除字段。新环境最终结构包含 `user`、`category`、`equipment`、`equipment_image`、`order`、`order_item`、`schedule`、`photographer`、`makeup_artist`、`maintenance_record`、`sys_config`。

旧 `db/migration/20261208_resource_booking.sql` 与 `db/seed/20261208_personnel_seed.sql` 保留为历史参考，不再作为默认执行入口。新环境统一使用 Flyway Maven 插件。

实际库与仓库 Entity/Mapper 的核对结果：Phase 1-3 审计时实际库结构对应 `V1 + V2`。Phase 4 代码和 Entity 已依赖 `V3` 的 `deleted` 字段，因此当前业务库在应用 `V3` 前不能直接部署新代码。实际库 `photographer`、`makeup_artist` 使用 `utf8mb4_0900_ai_ci`，其余业务表使用 `utf8mb4_unicode_ci`，迁移不改动既有排序规则。`sys_config` 当前无 Java 实体，也未参与业务查询，但已纳入 schema。

## 5. 核心业务流程

### 5.1 登录、注册与 JWT

登录流程：

1. `AuthController.login` 接收 `LoginRequest`。
2. `UserService.login` 按用户名查用户，检查禁用状态并使用 BCrypt 校验密码。
3. `JwtUtils.generateToken` 写入 `sub=username`、`userId`、`role`、签发时间和过期时间。
4. 前端将 token 和角色信息写入 Pinia 与 `localStorage`。
5. Axios 请求拦截器为非认证接口添加 `Authorization: Bearer <token>`。

JWT 请求校验流程：

1. `JwtAuthenticationFilter` 读取 Authorization Header。
2. `JwtUtils.validateToken` 校验签名和解析合法性。
3. 过滤器按用户名重新查询数据库用户，禁用账号不会恢复认证。
4. SecurityContext 使用数据库中的当前角色生成 authorities，而不是直接信任 Token 中旧角色。
5. `SecurityConfig` 对 `/api/admin/**` 和 `/api/upload` 要求 `ROLE_ADMIN`。

当前优点：旧 Token 在用户禁用后失效，角色变更会以数据库当前角色为准。  
当前缺口：注册接口未使用专用 DTO 和校验注解。

### 5.2 资源模型

资源统一类型为：

- `EQUIPMENT`
- `PHOTOGRAPHER`
- `MAKEUP_ARTIST`

器材使用容量模型：同一器材的有效档期数量按 `quantity` 汇总，`available_stock` 作为时段容量上限。摄影师和化妆师使用独占模型：同一 `resource_type + resource_id` 在重叠时段存在 `BOOKED/ACTIVE` 档期即冲突。

### 5.3 订单创建事务

`OrderService.createOrder` 在同一个事务内完成：

1. 校验开始时间早于结束时间。
2. 校验开始时间晚于业务时钟当前时间。
3. 解析资源类型、资源 ID、数量，并按稳定顺序去重：器材、摄影师、化妆师，类型内 ID 升序。
4. 按稳定顺序使用 `SELECT ... FOR UPDATE` 锁定资源行。
5. 器材按重叠档期 `quantity` 汇总后校验 `availableStock` 容量；人员检查可预约状态和重叠档期冲突。
6. 计算租金、押金和订单金额快照。
7. 保存订单主表。
8. 批量保存订单明细。
9. 每条明细创建一条 `BOOKED` 档期。

当前设计的有力点：

- 同一订单重复器材会累计本次数量，避免逐条校验绕过容量。
- 同一订单重复人员会被拒绝。
- 档期重叠判断统一为 `start_time < targetEnd AND end_time > targetStart`。
- 多资源订单使用固定锁顺序，不依赖请求参数顺序。
- 资源校验、订单、明细和档期在同一个事务内完成；失败时全部回滚。

### 5.4 状态流转与定时任务

订单状态：

```text
PENDING -> PAID -> RENTING -> COMPLETED
   |         |         |
   |         |         +-> OVERDUE -> COMPLETED
   |         +-> CANCELLED（租赁开始前）
   +-> CANCELLED
```

当前实现：

- 管理员审批 `PENDING -> PAID`。
- 管理员拒绝 `PENDING -> CANCELLED` 并取消档期。
- 用户仅可取消 `PENDING`。当前没有独立支付流水和退款流程，`PAID` 订单不能由用户直接取消。
- 定时任务将到达开始时间的 `PAID` 订单转为 `RENTING` 或 `OVERDUE`，并把 `BOOKED` 档期转为 `ACTIVE`。
- 定时任务将已过结束时间的 `RENTING` 订单转为 `OVERDUE`。
- 用户归还 `RENTING/OVERDUE -> COMPLETED`，档期转 `COMPLETED`。
- 所有人工状态操作先锁定订单行，再使用 `WHERE id = ? AND status = ?` 条件更新；重复审批、重复取消、重复归还和并发旧请求覆盖均被拒绝。
- 定时任务锁订单后重新检查当前状态，避免和人工审批、取消或归还互相覆盖。

### 5.5 前端 API、路由与状态

- `frontend/src/api/request.js` 统一 Axios `baseURL=/api`，对业务响应同时兼容 `code=200` 和 `success=true`。
- `frontend/src/api/index.js` 已覆盖现有后端主要接口。
- `frontend/src/router/index.js` 对管理端路由使用 `requiresAdmin` 元数据守卫。
- `frontend/src/store/user.js` 维护登录状态并从 `localStorage` 恢复。
- 前端管理端守卫只防止普通用户进入页面，真正的权限仍由后端执行。

## 6. 当前基线执行结果

### 6.1 后端测试

执行命令：

```powershell
cd backend
mvn -B clean test
```

结果：

- 编译 61 个主源码文件。
- 测试类 2 个，测试方法 5 个。
- `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`
- `BUILD SUCCESS`
- 存在编译期 deprecated API 提示，来源为 `JwtUtils`。

覆盖范围：

- `ImageUploadValidatorTest`
- `PageResultTest`

未覆盖：

- 登录、注册和 JWT。
- Spring Security 角色控制。
- 订单创建、库存、人员冲突和并发。
- 订单状态流转与定时任务。
- 数据库迁移。

### 6.1.1 Phase 1 后端测试结果

执行命令：

```powershell
cd backend
mvn -B test
```

结果：`Tests run: 34, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。

Phase 1 新增覆盖：

- `RegisterRequestValidationTest`：空用户名、空密码、非法邮箱、非法手机号、字段去空格和默认 `USER` 角色。
- `AuthControllerValidationTest`：注册接口 `@Valid` 返回 HTTP 400 和统一错误 JSON。
- `UserServiceTest`：BCrypt 存储、普通用户默认角色、用户名重复 409、空白密码拒绝。
- `JwtUtilsTest`：有效 Token、无效 Token、过期 Token 和 claims 读取。
- `SecurityIntegrationTest`：匿名访问管理 API、普通用户越权、管理员访问、无效/过期/禁用用户 Token、SPA 历史路由、未知 API 404。
- `GlobalExceptionHandlerTest`：业务异常 409、数据库约束 409、未知异常 500 且不泄露内部细节。
- `SpaFallbackFilterTest`：前端历史路由、API 路径和静态资源路径分流。

说明：本机沙箱内 Javac 无法遍历工作区目录，`mvn -B test` 需在沙箱外执行；项目 `pom.xml` 未保留任何临时构建兼容配置。

### 6.1.2 Phase 3 后端测试结果

已新增订单详情专项覆盖：

- `OrderDetailServiceTest`：用户查看自己的订单、用户拒绝他人订单、管理员查看任意订单、不存在订单、历史快照和多明细单次查询。
- `OrderDetailControllerSecurityTest`：匿名访问返回 401、普通用户访问管理详情返回 403、管理员详情接口可访问、用户详情接口可访问、订单不存在返回 404。
- `OrderDetailDatabaseIntegrationTest`：在独立 Phase 3 schema 上验证迁移历史只有 `V1`、`V2`，明细快照不随当前器材名称/价格变化，管理员用户摘要可返回。
- 数据库专项测试使用 `photography_rental_phase3_test_20261208_01`，未连接业务库 `photography_rental`，也未复用 Phase 2 schema。

实际结果：`mvn -B clean test` 为 `Tests run: 50, Failures: 0, Errors: 0, Skipped: 6`；其中 6 个 Skip 是未启用独立数据库环境时的 Phase 2/Phase 3 数据库测试。Phase 3 数据库专项单独执行为 `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0`。

### 6.1.3 Phase 4 后端测试结果

Phase 4 新增覆盖：

- `OrderStatusRulesTest`：用户取消仅允许 `PENDING`，审批/拒绝仅允许 `PENDING`，归还仅允许 `RENTING/OVERDUE`。
- `Phase4AdminDeletionSecurityTest`：普通用户和匿名用户不能调用人员删除接口。
- `Phase4BusinessIntegrationTest`：真实并发下单抢最后一件库存、真实并发预约同一摄影师、反序多资源请求、并发取消/审批、重复操作、过去预约、非法结束时间、人员删除保护、逻辑删除隐藏、历史快照和收入排除押金。
- `Phase4OrderRollbackIntegrationTest`：第二条例行档期写入失败后，订单、明细和档期全部回滚。

后端完整回归实际结果：`Tests run: 68, Failures: 0, Errors: 0, Skipped: 19`，`BUILD SUCCESS`。19 个 Skip 是未设置独立数据库环境时禁用的 Phase 2/3/4 数据库测试。

Phase 4 数据库专项实际结果：`Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。使用 MySQL `9.6.0`，独立 schema `photography_rental_phase4_test_20261208_01`，Flyway 应用 `V1 -> V2 -> V3`。

### 6.2 前端构建

执行命令：

```powershell
cd frontend
npm run build
```

结果：构建成功。

构建告警：

- `dist/assets/index-_U9BJqvV.js` 约 764.52 kB。
- `dist/assets/Charts-CQbbGSih.js` 约 1,122.42 kB。
- Vite 提示存在超过 500 kB 的 chunk。

Phase 1 前端测试结果：

```powershell
cd frontend
npm test
```

结果：5 个 Node 测试全部通过，覆盖 401/403/409/500 错误消息、认证请求识别和重复提示标记。

Phase 3 前端详情页面已接入用户与管理员订单详情 API；构建、路由直达和详情展示将在 `docs/history/PHASE_3_CHANGELOG.md` 记录实际验证结果。

Phase 4 前端测试结果：

- `npm test`：8/8 通过，新增订单规则测试覆盖用户取消、归还和管理员审批入口。
- `npm run build`：构建成功；既有主包约 764 kB、图表包约 1.12 MB 的 chunk 告警仍存在。

### 6.3 数据库检查

- MySQL 3306 端口可连接。
- 只读查询确认 `photography_rental` 存在 11 张表。
- 当前库已具备人员表、订单明细资源字段和档期资源字段。
- 仓库 SQL 不足以初始化全新数据库。

本次未启动 Spring Boot，原因是 `OrderService.refreshRentalStatuses` 会随应用启动运行并可能更新订单/档期状态，与“当前阶段不修改数据库现有数据”的规则冲突。

### 6.4 Git 状态

| 项 | 当前状态 |
| --- | --- |
| 当前分支 | `main` |
| 跟踪分支 | `origin/main` |
| 分支状态 | `ahead 2` |
| 跟踪文件修改 | 无 |
| 未跟踪项 | 15 项，包含人员模块、两份 SQL、`PROJECT_ANALYSIS_REPORT.md`、`uploads/.gitkeep` |

最近提交：

```text
5a82eee 2026-12-08 20:30:40 +0800 unversioned files push
39fe09a 2026-12-08 19:47:03 +0800 器材租赁 + 摄影师/化妆师档期预约
cc79e37 2026-08-31 22:46:32 +0800 前端：新增维保管理页面 + 器材图片上传 + 图表深色主题
```

### 6.5 敏感信息与硬编码检查

发现：

- `application.yml:8` 默认数据库密码为 `123456`。
- README 公开记录了该默认密码。
- JWT 密钥没有默认值，必须通过 `JWT_SECRET` 注入，这一点是正确的安全默认。
- `application.yml:30` 默认打印 MyBatis SQL，生产环境可能产生敏感数据日志。
- 未发现私钥、云访问密钥或真实生产 token。

### 6.6 文档与实际差异

| 文档声明 | 实际情况 |
| --- | --- |
| `README.md:105` 列出 `PROJECT_PLAN.md` | 根目录不存在 `PROJECT_PLAN.md` |
| `PROJECT_ANALYSIS_REPORT.md:46` 列出 `PROJECT_PLAN.md` | 根目录不存在 `PROJECT_PLAN.md` |
| 旧审计报告记录订单 8 条、明细 11 条 | 当前库实际为订单 18 条、明细 21 条 |
| 旧审计报告是仓库审计报告 | 该文件当前为未跟踪文件 |

除上述文档和数据库数据量差异外，旧审计报告中的主要源码风险与本报告基本一致。

## 7. 风险清单

### P0：影响核心功能、安全性或项目运行

#### P0-01 仓库无法从零初始化数据库

Phase 2 状态：已修复。Flyway `V1 -> V2` 可在独立空库建立全部 11 张业务表，迁移历史可追踪；应用启动不自动执行迁移。

- 问题名称：数据库初始化不可复现。
- 文件路径：`README.md:252`、`backend/src/main/resources/db/migration/20261208_resource_booking.sql:5`、`backend/src/main/resources/db/seed/20261208_personnel_seed.sql:5`。
- 具体代码位置：迁移脚本首条语句为 `ALTER TABLE order_item`；人员表创建位于迁移脚本第 54、67 行；仓库没有基础建表脚本。
- 当前实现：现有数据库可直接运行，但仓库只提交增量迁移和种子数据。
- 可能产生的后果：新开发机、CI 集成测试、验收环境和生产环境无法只靠仓库建立数据库；部署结果依赖历史数据库状态。
- 建议解决方案：新增完整基础 schema SQL 或接入 Flyway/Liquibase；把基础建表、资源预约迁移、人员种子拆成可追踪版本。
- 依赖的其他修改：需要按当前库导出一致 DDL，确认 MySQL 8.0+ 兼容性；CI 增加迁移验证。
- 验收方式：空 MySQL 8.0+ 实例按文档执行脚本后，所有表、索引、外键存在；后端可在无业务数据时启动；重复执行策略明确且不会静默破坏数据。

#### P0-02 注册接口缺少服务端参数校验

Phase 1 状态：已修复。Controller 已改用 `RegisterRequest`，用户名、密码、邮箱和手机号均有服务端校验；Service 强制默认 `USER` 角色并使用 BCrypt。

- 问题名称：无效账号可以写入数据库。
- 文件路径：`backend/src/main/java/com/photography/rental/controller/AuthController.java:24`、`backend/src/main/java/com/photography/rental/service/UserService.java:56`、`backend/src/main/java/com/photography/rental/entity/User.java:10`。
- 具体代码位置：`register(@Valid @RequestBody User user)` 直接接收实体；`User` 实体没有任何校验注解；`UserService.register` 只检查用户名重复，随后直接 BCrypt 编码并保存。
- 当前实现：空用户名、空密码等请求可以通过 Controller 进入 Service，数据库约束或后续运行错误才可能兜底。
- 可能产生的后果：写入无效用户；账号规则不一致；安全审计和后续登录流程产生异常数据。
- 建议解决方案：新增 `RegisterRequest` DTO，使用 `@NotBlank`、`@Size`、手机号/邮箱格式校验；Service 只接收 DTO；禁止客户端提交 `id`、`role`、`status`。
- 依赖的其他修改：前端注册表单校验与后端保持一致；补充注册接口测试；统一错误响应。
- 验收方式：空用户名、空密码、超长字段、非法手机号均返回 400 且数据库无新增记录；合法注册成功并返回登录可用账号。

#### P0-03 订单明细不可查询，管理员审批不可审计

Phase 3 状态：已修复。`GET /api/orders/{id}` 和 `GET /api/admin/orders/{id}` 返回订单主表及 `order_item` 快照，用户订单列表和管理员订单列表均提供详情入口。

- 问题名称：订单业务闭环缺少明细视图。
- 文件路径：`backend/src/main/java/com/photography/rental/controller/OrderController.java:52`、`backend/src/main/java/com/photography/rental/controller/AdminController.java:70`、`frontend/src/views/Orders.vue:18`、`frontend/src/views/admin/OrderManage.vue:20`。
- 具体代码位置：用户订单和后台订单接口返回 `Page<Order>`；前端订单表仅展示订单号、金额、状态、起止时间；`OrderItemMapper` 只有热门器材统计。
- 当前实现：订单详情 API、DTO、用户详情页和管理员详情页均已接入；详情不逐条查询当前资源表，避免 N+1，并保留历史名称、单价、押金和小计快照。
- 可能产生的后果：用户无法确认自己预约了哪些器材/人员；管理员审批前看不到订单内容；争议处理和历史核对困难。
- 建议解决方案：增加 `OrderDetailResponse`，返回订单主表、明细、档期；提供用户和后台订单详情接口；前端增加详情抽屉或页面。
- 依赖的其他修改：保持 `order_item` 价格快照字段稳定；补充权限校验，用户只能查看自己的订单。
- 验收方式：用户端和管理端均可查看明细中的资源类型、名称快照、数量和金额；普通用户访问他人订单返回 403；管理员可基于详情完成审批。

#### P0-04 生产静态托管缺少 SPA fallback，深层路由不可直达

Phase 1 状态：已修复。前端 GET/HEAD 历史路由回退到 `index.html`，`/api/**`、`/uploads/**`、`/assets/**` 不参与回退；Spring Security 仅放行前端页面请求，管理 API 仍要求 ADMIN。

- 问题名称：Vue history 路由与后端静态资源托管不匹配。
- 文件路径：`frontend/src/router/index.js:111`、`backend/src/main/java/com/photography/rental/config/SecurityConfig.java:70`、`backend/src/main/java/com/photography/rental/config/WebConfig.java:21`。
- 具体代码位置：前端使用 `createWebHistory()`；安全配置只放行 `/`、`/index.html`、`/assets/**` 等；`WebConfig` 把 `/**` 映射到 `frontend/dist` 目录，但没有回退到 `index.html`。
- 当前实现：Vite 开发服务器能处理 history 路由；后端自托管构建产物时不能。
- 可能产生的后果：生产环境刷新 `/home`、`/equipment/1`、`/admin/orders` 等地址会被 Security 拦截或静态资源解析失败。
- 建议解决方案：为前端非 API GET 路由提供 `forward:/index.html`，并确保 `/api/**`、`/uploads/**` 优先匹配；安全白名单只放开前端页面路径，不放开 API。
- 依赖的其他修改：调整 `SecurityConfig` 顺序和 `WebConfig` 控制器；补生产托管烟雾测试。
- 验收方式：使用 `frontend/dist` 启动后端后，直接访问 `/`、`/home`、`/equipment/1`、`/admin/orders` 均返回前端 HTML；未登录访问 `/api/admin/**` 仍被拒绝。

### P1：影响业务闭环或数据正确性

#### P1-01 默认数据库口令和开发日志配置存在部署风险

- 问题名称：弱默认数据库凭据与 SQL 日志默认开启。
- 文件路径：`backend/src/main/resources/application.yml:8`、`backend/src/main/resources/application.yml:30`、`README.md:188`。
- 具体代码位置：`password: ${DB_PASSWORD:123456}`；`log-impl: org.apache.ibatis.logging.stdout.StdOutImpl`。
- 当前实现：未设置环境变量时自动使用 `root/123456`；所有环境默认打印 SQL。
- 可能产生的后果：部署遗漏环境变量时使用弱口令；生产日志暴露参数和业务数据。
- 建议解决方案：拆分 `application-dev.yml` 与生产配置；生产配置强制数据库密码环境变量；生产关闭 SQL stdout 日志。
- 依赖的其他修改：部署文档、CI 环境配置、`.env.example`。
- 验收方式：生产配置缺少数据库密码时启动明确失败；开发配置仍可本地运行；生产日志不包含完整 SQL 参数。

#### P1-02 业务错误 HTTP 状态码与安全错误契约不一致

Phase 1 状态：已修复。业务异常、参数校验、数据库约束和未知异常返回匹配 HTTP 状态码；认证失败与权限不足由统一 JSON 处理器返回 401/403。

- 问题名称：异常响应契约不统一。
- 文件路径：`backend/src/main/java/com/photography/rental/common/GlobalExceptionHandler.java:18`、`backend/src/main/java/com/photography/rental/common/Result.java:23`、`frontend/src/api/request.js:21`。
- 具体代码位置：全局异常处理方法返回 `Result<Void>`，未使用 `ResponseEntity` 或 HTTP 状态码；业务 body 中写 401/404 但 HTTP 实际为 200。Spring Security 未登录/无权限返回自身状态且没有统一 JSON。
- 当前实现：前端依赖 `res.code` 判断业务成功，同时 Axios 错误分支处理 401/403。
- 可能产生的后果：调用方、日志、网关和测试工具会把业务失败识别为 HTTP 成功；前端可能重复提示或无法可靠区分错误类型。
- 建议解决方案：在全局异常处理中设置对应 HTTP 状态；为 Security 配置统一 JSON `AuthenticationEntryPoint` 和 `AccessDeniedHandler`；统一 Axios 错误提取。
- 依赖的其他修改：所有前端 API 调用、测试和外部调用契约。
- 验收方式：密码错误返回 HTTP 401；资源不存在返回 404；库存冲突返回 409；未登录和无权限返回统一 JSON。

#### P1-03 核心业务没有自动化测试

Phase 4 状态：已修复核心覆盖。Phase 1 补充注册、JWT、Security、SPA 路由和异常契约测试；Phase 2/3 补充迁移和订单详情测试；Phase 4 补充真实数据库并发、回滚、状态流转、人员删除和收入口径测试。未运行的实际 MySQL 8.0 CI 仍不能视为已通过。

- 问题名称：订单、鉴权和迁移缺少回归保护。
- 文件路径：`backend/src/test/java/com/photography/rental/common/ImageUploadValidatorTest.java:10`、`backend/src/test/java/com/photography/rental/common/PageResultTest.java:10`。
- 具体代码位置：当前只有 2 个测试类，共 5 个测试方法。
- 当前实现：公共工具类有单元测试；核心 Service、Controller、Security、数据库 SQL 没有测试。
- 可能产生的后果：订单库存、人员冲突、状态流转、JWT 权限和迁移脚本回归难以发现；并发设计无法被证明。
- 建议解决方案：增加 Testcontainers MySQL 集成测试、MockMvc 鉴权测试、订单创建并发测试、定时任务状态测试和迁移初始化测试。
- 依赖的其他修改：先完成基础 schema/迁移；测试环境不能复用生产数据。
- 验收方式：CI 覆盖注册、登录、管理员拒绝、库存不足、人员冲突、取消/拒绝/归还档期释放和迁移建库。

#### P1-04 人员物理删除未检查有效档期和历史引用

Phase 4 状态：已修复。人员表增加 `deleted` 逻辑删除字段；存在 `BOOKED/ACTIVE` 档期时删除返回 409；无有效档期人员执行逻辑删除；历史订单继续读取 `order_item` 快照。

- 问题名称：删除摄影师/化妆师可能破坏已有预约。
- 文件路径：`backend/src/main/java/com/photography/rental/service/PhotographerService.java:54`、`backend/src/main/java/com/photography/rental/service/MakeupArtistService.java:54`。
- 具体代码位置：两个 `delete` 方法直接调用 `removeById`，没有查询 `schedule` 或 `order_item`。
- 当前实现：人员可被管理员通过后台 CRUD 直接删除。
- 可能产生的后果：已有 `BOOKED/ACTIVE` 档期保留，但对应人员记录消失；历史订单只能依赖名称快照；后续状态处理或详情展示异常。
- 建议解决方案：优先使用逻辑删除或 `UNAVAILABLE`；物理删除前阻止存在有效档期；历史订单保持快照可读。
- 依赖的其他修改：人员表增加逻辑删除字段或明确业务限制；订单详情接口。
- 验收方式：存在未来有效档期时删除返回 409；删除不可用且无有效档期的人员成功；历史订单详情仍可展示名称。

#### P1-05 收入趋势把押金计入收入

Phase 4 状态：已修复当前统计口径。收入趋势只统计 `COMPLETED` 订单的 `total_amount - COALESCE(discount_amount, 0)`，排除押金；由于没有支付/退款流水，该值仍称为租金应计收入，而不是已核实现金收入。

- 问题名称：图表收入口径包含可退押金。
- 文件路径：`backend/src/main/java/com/photography/rental/service/OrderService.java:152`、`backend/src/main/java/com/photography/rental/mapper/OrderMapper.java:15`、`frontend/src/views/admin/Charts.vue:81`。
- 具体代码位置：下单时 `actualAmount = totalAmount + depositAmount`；收入趋势 SQL 对 `actual_amount` 求和。
- 当前实现：`actual_amount` 作为实付金额展示是合理的，但被图表当作租金收入。
- 可能产生的后果：近 7 天收入趋势虚高；运营判断失真。
- 建议解决方案：图表改用不含押金的租金收入口径，例如 `total_amount - discount_amount`，或在订单表拆分可退押金与净租金统计。
- 依赖的其他修改：明确金额口径；同步图表标题和验收数据。
- 验收方式：同一订单租金 100、押金 200 时，收入趋势增加 100 而不是 300。

#### P1-06 多资源订单存在潜在死锁风险

Phase 4 状态：已修复锁顺序。订单按固定资源类型顺序和类型内 ID 升序锁定资源行，反序请求真实并发测试通过。

- 问题名称：行锁获取顺序依赖请求条目顺序。
- 文件路径：`backend/src/main/java/com/photography/rental/service/OrderService.java:65`、`backend/src/main/java/com/photography/rental/service/OrderService.java:108`。
- 具体代码位置：订单按请求列表循环，每个器材/人员随请求顺序执行 `SELECT ... FOR UPDATE`。
- 当前实现：两个订单若以不同顺序锁定相同多个资源，可能形成循环等待。
- 可能产生的后果：高并发下出现 MySQL 死锁，部分下单失败；用户看到不可解释错误。
- 建议解决方案：先规范化并排序资源锁顺序，再按统一顺序加锁；为可重试死锁增加有限次数重试或明确 409。
- 依赖的其他修改：并发测试和订单日志。
- 验收方式：并发交叉资源订单测试无死锁失败，或死锁可被稳定识别并重试成功。

#### P1-07 后端接受过去时间预约

Phase 4 状态：已修复。服务端使用可注入业务 `Clock` 拒绝不晚于当前时间的开始时间，并继续拒绝结束时间不晚于开始时间；测试使用固定时间而非运行时真实时钟。

- 问题名称：订单时间只校验先后，不校验未来时间。
- 文件路径：`backend/src/main/java/com/photography/rental/service/OrderService.java:49`、`frontend/src/views/EquipmentDetail.vue:52`、`frontend/src/views/PersonnelDetail.vue:152`。
- 具体代码位置：Service 只判断 `startTime.isBefore(endTime)`；器材详情未禁用过去日期；人员详情的 `disablePastDate` 允许昨天和今天已过去的小时。
- 当前实现：用户可以提交已过期或即将过期的时段。
- 可能产生的后果：审批后定时任务立即把订单转为 `OVERDUE`；业务数据语义异常；用户看到错误状态。
- 建议解决方案：后端拒绝 `startTime <= now()` 或执行最小提前预约规则；前端日期时间组件同步限制。
- 依赖的其他修改：业务规则确认；定时任务测试。
- 验收方式：过去时间下单返回 400；未来时间正常创建；审批后状态按时间预期流转。

#### P1-08 已支付但未开始的订单前端没有取消入口

Phase 4 状态：规则已统一并调整。当前项目没有退款流程，`PAID` 订单不允许用户取消；后端只允许 `PENDING -> CANCELLED`，前端只对待审核订单显示取消入口。此规则优先保证不产生无法处理的支付/退款语义。

- 问题名称：前后端取消能力不一致。
- 文件路径：`backend/src/main/java/com/photography/rental/service/OrderService.java:222`、`frontend/src/views/Orders.vue:44`。
- 具体代码位置：后端允许 `PAID` 且开始时间未到时取消；前端仅 `PENDING` 显示取消按钮。
- 当前实现：接口能力存在，页面不可达。
- 可能产生的后果：用户无法通过 UI 取消已审批未开始订单；只能联系管理员或直接调用接口。
- 建议解决方案：前端显示条件改为 `PENDING` 或 `PAID && startTime > now`，并保留后端最终校验。
- 依赖的其他修改：时间显示和状态说明；错误提示。
- 验收方式：已支付未开始订单显示取消按钮并可释放档期；已进入租赁期的已支付订单不显示取消。

#### P1-09 器材主数据只能通过数据库维护

- 问题名称：管理端缺少器材新增、编辑和分类维护。
- 文件路径：`backend/src/main/java/com/photography/rental/controller/AdminController.java:40`、`backend/src/main/java/com/photography/rental/controller/AdminController.java:50`、`backend/src/main/java/com/photography/rental/controller/AdminController.java:58`。
- 具体代码位置：后台器材接口只有分页列表、状态切换和图片更新；没有新增、编辑核心信息、库存调整和分类 CRUD。
- 当前实现：器材和分类初始数据依赖数据库或外部 SQL。
- 可能产生的后果：新器材无法通过系统录入；价格、库存、分类错误只能手工改库；管理系统闭环不完整。
- 建议解决方案：补充器材与分类管理 DTO、校验、CRUD 和前端页面；库存语义按 `available_stock` 容量模型设计。
- 依赖的其他修改：基础 SQL、库存规则、文件上传关联。
- 验收方式：管理员可在 UI 新增器材、编辑价格库存和分类，用户端实时可见；非法库存和价格被拒绝。

### P2：工程质量和用户体验

#### P2-01 器材分类与关键词不能组合筛选

- 问题名称：列表筛选条件在前后端不一致。
- 文件路径：`frontend/src/views/Equipment.vue:105`、`backend/src/main/java/com/photography/rental/controller/EquipmentController.java:22`。
- 具体代码位置：前端同时发送 `categoryId` 和 `keyword`；后端只要存在 `keyword` 就调用 `searchByName`，忽略 `categoryId`。
- 当前实现：关键词搜索会丢失当前分类过滤。
- 可能产生的后果：用户搜索结果超出所选分类，筛选体验不符合预期。
- 建议解决方案：Service 查询始终按可选 `categoryId` 和可选 `keyword` 组合条件。
- 依赖的其他修改：无。
- 验收方式：选择分类并输入关键词时只返回该分类下的匹配器材。

#### P2-02 迁移脚本未版本化且不可重复执行

Phase 2 状态：已修复。旧迁移已整理为 `V2__resource_booking.sql`，人员演示数据为可选 `V100`；重复执行 Flyway migrate 不再重复执行已完成迁移。

- 问题名称：人工迁移存在执行顺序和环境漂移风险。
- 文件路径：`backend/src/main/resources/db/migration/20261208_resource_booking.sql:5`、`backend/src/main/resources/db/migration/20261208_resource_booking.sql:27`。
- 具体代码位置：脚本直接 `ALTER TABLE ... ADD COLUMN`，没有版本表、存在性检查或回滚。
- 当前实现：README 要求人工执行一次。
- 可能产生的后果：重复执行失败；漏执行导致运行错误；不同环境结构不一致。
- 建议解决方案：接入 Flyway/Liquibase；以基线 schema 加版本迁移管理；提供回滚或恢复说明。
- 依赖的其他修改：P0-01。
- 验收方式：空库自动迁移成功；重复启动不会重复执行；迁移历史可查询。

#### P2-03 上传文件可能留下孤儿文件

- 问题名称：文件系统写入与数据库关联不一致。
- 文件路径：`backend/src/main/java/com/photography/rental/controller/FileUploadController.java:72`、`backend/src/main/java/com/photography/rental/service/FileUploadService.java:30`。
- 具体代码位置：`file.transferTo(dest)` 先落盘，之后调用 `associateImage` 写数据库；关联失败时没有删除文件。
- 当前实现：文件与数据库不在同一事务边界。
- 可能产生的后果：孤立文件占用空间；运维无法判断文件是否有效。
- 建议解决方案：数据库失败时补偿删除文件；增加孤儿文件清理任务或对象存储方案。
- 依赖的其他修改：上传测试与日志。
- 验收方式：模拟数据库失败后文件不存在；正常上传文件与数据库记录一致。

#### P2-04 前端缺失 lint、类型检查和测试脚本

- 问题名称：前端质量门禁只有构建。
- 文件路径：`frontend/package.json:6`。
- 具体代码位置：脚本只有 `dev`、`build`、`preview`。
- 当前实现：CI 仅执行生产构建。
- 可能产生的后果：未使用变量、错误依赖、组件逻辑回归只能在运行时发现。
- 建议解决方案：增加 ESLint、Vitest 或 Playwright；至少覆盖登录、下单、订单列表和管理员审批。
- 依赖的其他修改：CI 工作流。
- 验收方式：CI 增加 lint/test 并通过。

#### P2-05 文档引用失真的项目计划文件

- 问题名称：`PROJECT_PLAN.md` 缺失，旧报告部分内容过期。
- 文件路径：`README.md:105`、`PROJECT_ANALYSIS_REPORT.md:46`。
- 具体代码位置：两份文档都列出根目录 `PROJECT_PLAN.md`，实际不存在。
- 当前实现：README 和旧审计报告仍引用失效文件；旧报告中的数据库行数已过期。
- 可能产生的后果：新成员无法获得计划，审计材料可信度下降。
- 建议解决方案：创建并提交 `PROJECT_PLAN.md`，或移除失效引用；把本基线作为当前正式基线。
- 依赖的其他修改：无。
- 验收方式：文档中的路径全部存在；报告状态标记为已跟踪或明确为临时文件。

#### P2-06 前端构建包体偏大

- 问题名称：主包和图表包超过 Vite 告警阈值。
- 文件路径：`frontend/src/views/admin/Charts.vue:44`、`frontend/package.json:14`。
- 具体代码位置：图表页 `import * as echarts from 'echarts'`，ECharts 全量进入异步 chunk。
- 当前实现：主包约 764 kB，图表包约 1.12 MB。
- 可能产生的后果：首次访问和图表页加载慢，移动网络体验差。
- 建议解决方案：使用 `echarts/core` 按需引入图表和组件；检查 Element Plus 自动注册图标与组件；配置 chunk 拆分。
- 依赖的其他修改：无。
- 验收方式：生产构建无大 chunk 告警或包体明显下降，图表功能保持。

### P3：非必要优化

#### P3-01 Redis 已引入但未使用

- 问题名称：未落地缓存基础设施。
- 文件路径：`backend/pom.xml:83`、`backend/src/main/java/com/photography/rental/config/RedisConfig.java:13`。
- 具体代码位置：存在 Redis dependency 和 `RedisTemplate` Bean，代码中无业务读写。
- 当前实现：Redis 配置为预留。
- 可能产生的后果：增加依赖和部署认知成本；若未来直接启用需补连接健康检查。
- 建议解决方案：明确保留为后续能力，或移除依赖并减少运维面。
- 依赖的其他修改：缓存设计。
- 验收方式：README 明确 Redis 未启用，或移除后构建和启动不依赖 Redis。

#### P3-02 后台用户管理只有查询接口

- 问题名称：用户管理接口与页面不完整。
- 文件路径：`backend/src/main/java/com/photography/rental/controller/AdminController.java:93`、`frontend/src/router/index.js:65`。
- 具体代码位置：后端有 `/api/admin/users/list`，前端路由没有用户管理页面。
- 当前实现：管理员无法通过 UI 查看或禁用用户。
- 可能产生的后果：用户治理依赖数据库；账号禁用能力不可操作。
- 建议解决方案：在需要用户运营时补充页面、启用/禁用接口和审计日志。
- 依赖的其他修改：安全审计、用户状态规则。
- 验收方式：管理员可分页查看用户并禁用账号；被禁用用户旧 token 失效。

#### P3-03 角色和登录信息只本地持久化，启动时不主动刷新

- 问题名称：前端本地角色可能滞后于数据库。
- 文件路径：`frontend/src/store/user.js:6`、`frontend/src/store/user.js:36`。
- 具体代码位置：Pinia 初始值直接从 `localStorage` 读取；`fetchUserInfo` 存在但未在应用启动时强制调用。
- 当前实现：后端权限仍校验数据库角色，但前端导航可能暂时显示旧角色。
- 可能产生的后果：角色变更后用户看到错误管理入口，实际接口被拒。
- 建议解决方案：应用启动时使用有效 token 调用 `/api/user/info` 刷新角色和用户信息；失败则清理登录态。
- 依赖的其他修改：统一 401 契约。
- 验收方式：管理员被降级后刷新前端，管理入口消失；普通用户升级后刷新可显示管理入口。

## 8. 开发依赖关系

1. 基础数据库 schema 是所有后续开发的前置条件。订单详情、集成测试、CI 数据库验证都依赖它。
2. 注册 DTO 和统一错误契约应先于前端错误处理和登录注册体验优化完成。
3. 订单详情接口应先于订单审批页面增强、用户订单详情、历史订单和运营统计扩展。
4. 人员删除保护依赖订单和档期查询能力，不能独立调整数据结构语义。
5. 定时任务和状态流转测试依赖可控时间测试、数据库事务测试和订单详情查询。
6. 生产路由修复依赖 `SecurityConfig` 和 `WebConfig` 的协同调整，不能只改其中一个。

## 9. 建议执行顺序

1. 补齐基础数据库 schema 和迁移机制，建立空库初始化验收。
2. 增加注册专用 DTO 和服务端校验，补充注册/登录测试。
3. 统一异常和 Security 错误响应契约，调整前端 Axios 错误处理。
4. 增加订单详情 API、订单明细返回和用户/管理员详情 UI。
5. 修复生产 SPA fallback 和静态路由安全白名单。
6. 增加订单核心集成测试与并发测试，再继续新增业务功能。
7. 修复人员删除、收入口径、过去时间、已支付取消入口等 P1 问题。
8. 最后处理筛选体验、迁移治理、上传补偿、前端质量和包体优化。

## 10. 开发过程中必须保护的模块

| 模块 | 原因 |
| --- | --- |
| `OrderService` | 订单创建、并发锁、库存容量、人员冲突和状态流转核心 |
| `ScheduleService` / `ScheduleMapper` | 档期占用与冲突判断的唯一事实来源 |
| `SecurityConfig` / `JwtAuthenticationFilter` / `JwtUtils` / `UserService` | 认证与管理员权限边界 |
| `backend/src/main/resources/db/**` | 数据库初始化和迁移；不得删除或随意重排 |
| `backend/src/main/resources/application.yml` | JWT、数据库、CORS、上传和定时任务配置 |
| `frontend/src/api/request.js` / `frontend/src/api/index.js` | 全站 API 契约和 token 处理 |
| `frontend/src/router/index.js` / `frontend/src/store/user.js` | 页面入口、角色守卫和登录态 |
| `frontend/src/views/Orders.vue` / `frontend/src/views/admin/OrderManage.vue` | 订单闭环主要用户界面 |
| `frontend/src/views/EquipmentDetail.vue` / `PersonnelDetail.vue` | 下单入口与资源预约体验 |

## 11. 最终判断

是否可以直接开始正式开发：`P0-02`、`P0-04`、`P0-01/P2-02`、`P0-03` 和 Phase 4 核心正确性事项已完成，项目具备继续迭代条件。部署前必须先受控应用 `V3`；当前主要剩余风险是支付/退款流水缺失、MySQL 8.0 CI 未实际运行、真实浏览器 E2E 尚未纳入项目测试套件，以及上传文件补偿。

最需要优先处理的 5 个问题：

1. 推送后确认 MySQL 8.0 CI 迁移任务和 Phase 4 并发测试实际通过并记录运行结果。
2. 在部署前对目标环境备份、预检并受控应用 `V3` 人员逻辑删除迁移。
3. 设计独立支付流水、退款和押金退还记录，避免从订单状态反推实际收退款。
4. 将数据库口令和 SQL 日志按开发/生产环境拆分。
5. 把订单详情和关键订单流程纳入前端组件或 E2E 回归测试。
