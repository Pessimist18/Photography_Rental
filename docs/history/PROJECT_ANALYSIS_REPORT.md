# 摄影装备租赁管理系统项目分析报告

> **历史版本说明（2026-12-09）**：本文是 Phase 1 修复前的只读审计快照，保留历史证据和当时的风险判断。文中“缺少 XX”等结论不代表当前状态；当前开发与验收基线见 [docs/DEVELOPMENT_BASELINE.md](docs/DEVELOPMENT_BASELINE.md)。  
> 审计日期：2026-12-08  
> 审计范围：当前工作区全部源码、配置、文档、SQL、测试、Git 状态，以及本机可连接的 `photography_rental` 数据库  
> 审计方式：只读代码审查、测试与构建、后端启动与接口烟雾测试、MySQL 元数据读取  
> 代码变更：未修改业务代码

## 结论摘要

该项目是一个结构完整、业务方向明确的 Spring Boot + Vue 3 前后端分离系统，核心价值在于“器材租赁 + 摄影师/化妆师档期预约”的统一资源建模，以及订单、档期、库存和人员独占资源的联动处理。

当前项目已达到“本地可编译、可启动、可演示主要页面”的阶段，后端测试和前端生产构建均通过。但它还没有达到“新环境可稳定复现、可部署、可完整验收”的状态，主要短板集中在：

1. 生产环境前端 history 路由会被后端安全链拦截，直接访问 `/home`、`/admin/orders` 等地址返回 HTTP 403。
2. 业务异常统一返回 HTTP 200，未登录、无效 Token、无权限访问返回 HTTP 403 且没有统一 JSON 响应，前后端错误契约不一致。
3. 注册接口缺少后端参数校验，空用户名、空密码可以被保存为正常用户。
4. 订单只有主表列表接口，没有订单明细查询和详情页，管理员审批时无法查看订单包含哪些器材或人员。
5. 仓库缺少完整基础建表脚本，迁移脚本未接入 Flyway/Liquibase，无法从零稳定初始化数据库。
6. 自动化测试只有 5 个公共工具测试，没有覆盖订单事务、库存并发、人员冲突、鉴权、数据库迁移和前端关键流程。

综合判断：

| 维度 | 评价 |
| --- | --- |
| 项目定位 | 适合作为毕业设计、课程项目、初级 Java 全栈求职项目 |
| 架构完整度 | 较高，前后端分层清晰，核心资源模型有设计意识 |
| 功能完整度 | 中等，主流程已有，但订单详情、支付、可用档期查询和部分后台管理缺失 |
| 工程质量 | 中等，命名和结构较好，但测试、异常契约、部署和数据库工程化不足 |
| 演示成熟度 | 中等偏低，需要修复高优先级问题并准备演示数据、截图和验收记录 |
| 生产可用性 | 偏低，不建议包装成生产级系统 |
| 简历可用性 | 可用，但应强调技术点和业务建模，不宜宣称“完整商业系统”或“高并发生产系统” |

## 1. 项目整体架构

### 1.1 仓库与运行形态

项目采用单仓库结构：

```text
Spring_Photography_Rental/
├── backend/                         Spring Boot 后端
├── frontend/                        Vue 3 前端
├── uploads/                         上传文件目录
├── .github/workflows/ci.yml         CI：后端测试 + 前端构建
├── README.md                        项目说明
└── PROJECT_PLAN.md                  开发与验收计划
```

本地开发时前端通过 Vite 独立运行，`/api` 和 `/uploads` 代理到 `http://localhost:8080`。生产构建后，后端 `WebConfig` 尝试直接托管 `frontend/dist`。

### 1.2 后端架构

后端采用典型 MVC 分层：

```text
HTTP 请求
  -> Spring Security + JWT 过滤器
  -> Controller
  -> Service
  -> MyBatis-Plus Mapper
  -> MySQL
```

主要包职责：

| 包 | 职责 |
| --- | --- |
| `common` | 统一响应、业务异常、全局异常处理、JWT、分页结果、资源类型、图片校验 |
| `config` | Spring Security、Web 静态资源、MyBatis-Plus 分页、Redis、自动填充 |
| `controller` | 用户端和管理端 REST 接口 |
| `service` | 订单事务、资源校验、人员管理、维保记录、文件上传关联 |
| `mapper` | MyBatis-Plus BaseMapper 与少量自定义 SQL |
| `entity` | 数据库实体和人员预约共享接口 |
| `dto` | 登录和订单请求/响应 DTO |

### 1.3 前端架构

前端是 Vue 3 单页应用：

```text
浏览器
  -> Vue Router
  -> Layout + 页面组件
  -> Pinia 用户状态
  -> Axios API 封装
  -> 后端 REST API
```

主要页面模块：

| 模块 | 页面 |
| --- | --- |
| 公共端 | 首页、登录注册、器材浏览、器材详情、摄影师/化妆师列表与详情、我的订单 |
| 管理端 | 数据看板、器材管理、订单管理、人员管理、维保管理、数据图表 |

前端路由使用 `createWebHistory()`，适合开发服务器，但当前后端静态托管没有配套 SPA fallback，也没有放开非 API 前端路由的安全访问。

### 1.4 核心业务流程

核心预约链路如下：

1. 用户登录并获取 JWT。
2. 用户选择器材、摄影师或化妆师及时间区间。
3. 后端在一个事务内校验资源状态、库存或人员冲突。
4. 保存订单、订单明细和档期记录。
5. 管理员审批订单，状态从 `PENDING` 变为 `PAID`。
6. 定时任务在开始时间后把订单转为 `RENTING` 或 `OVERDUE`，并把档期从 `BOOKED` 转为 `ACTIVE`。
7. 用户归还，订单变为 `COMPLETED`，档期变为 `COMPLETED`。
8. 取消或拒绝订单时，档期变为 `CANCELLED`，释放时段占用。

整体业务建模是项目最有价值的部分。

## 2. 前后端技术栈

### 2.1 后端技术栈

| 技术 | 实际版本/说明 | 评价 |
| --- | --- | --- |
| Java | 17 | 版本清晰，符合 Spring Boot 3 要求 |
| Spring Boot | 3.2.5 | 主流稳定 |
| Spring Security | Spring Boot 3.2.x 默认版本 | 支持无状态 JWT 鉴权 |
| JJWT | 0.12.3 | 用于签发和解析 JWT |
| MyBatis-Plus | 3.5.5 | CRUD 和分页实现简洁 |
| MySQL | 本机实际为 9.6.0，项目文档目标为 8.0+ | 本机可运行，但需注意版本差异 |
| Redis | Spring Data Redis 依赖存在 | 当前核心流程未使用，属于预留基础设施 |
| Validation | Jakarta Validation | 登录 DTO 和订单 DTO 有约束，注册实体缺少约束 |
| JUnit 5 | Spring Boot Test 默认依赖 | 仅覆盖少量工具类 |

### 2.2 前端技术栈

| 技术 | 实际版本 | 评价 |
| --- | --- | --- |
| Vue | 3.5.41 | 主流 |
| Vite | 8.2.1 | 构建速度快，Node 版本要求较高 |
| Element Plus | 2.14.4 | 后台表格、表单、弹窗的主要组件库 |
| Pinia | 4.0.3 | 用户状态管理 |
| Vue Router | 5.2.0 | 使用 history 路由 |
| Axios | 1.19.0 | 统一请求封装 |
| ECharts | 6.1.0 | 管理端图表 |
| vue-echarts | 8.1.0 | 依赖存在，但图表页面实际直接使用 `echarts.init` |

### 2.3 工程与 CI

| 项目 | 当前状态 |
| --- | --- |
| 后端测试命令 | `mvn -B test` |
| 前端构建命令 | `npm run build` |
| CI | GitHub Actions，后端测试 + 前端构建 |
| 前端 lint/typecheck | 未配置 |
| 后端集成测试 | 未配置 |
| E2E/浏览器测试 | 未配置 |
| API 文档/OpenAPI | 未配置 |

实测结果：

- 后端 `mvn -B test` 通过，5 个测试全部成功。
- 前端 `npm run build` 通过。
- 前端构建警告：主包约 764 KB，图表包约 1.12 MB，均超过 Vite 默认 500 KB 告警阈值。
- 后端在配置 `JWT_SECRET` 后可成功启动并连接本机 MySQL。

## 3. 数据库表结构

### 3.1 数据库概况

本机 `photography_rental` 数据库可连接，当前包含 10 张业务表和 1 张系统配置表：

| 表 | 当前数据量 | 说明 |
| --- | ---: | --- |
| `user` | 3 | 用户、管理员、角色和状态 |
| `category` | 6 | 器材分类 |
| `equipment` | 8 | 器材、库存、价格、状态、图片 JSON |
| `equipment_image` | 4 | 器材图片明细 |
| `order` | 8 | 订单主表 |
| `order_item` | 11 | 订单资源明细和价格快照 |
| `schedule` | 11 | 器材/人员档期占用 |
| `maintenance_record` | 1 | 维保记录 |
| `photographer` | 2 | 摄影师 |
| `makeup_artist` | 3 | 化妆师 |
| `sys_config` | 3 | 系统配置，当前代码未读取 |

所有业务表均为 InnoDB。

### 3.2 表结构与关系

#### `user`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | bigint PK | 主键 |
| `username` | varchar(50) unique | 用户名 |
| `password` | varchar(255) | BCrypt 密码 |
| `real_name` | varchar(50) | 真实姓名 |
| `phone` | varchar(20) | 手机号 |
| `email` | varchar(100) | 邮箱 |
| `avatar` | varchar(255) | 头像 |
| `role` | enum(`USER`,`ADMIN`) | 角色 |
| `status` | tinyint | 0 禁用，1 正常 |
| `created_at` / `updated_at` | datetime | 时间字段 |

关系：

- `order.user_id -> user.id`
- `maintenance_record.created_by -> user.id`

#### `category`

字段包括 `id`、`name`、`icon`、`sort`、`created_at`。

关系：

- `equipment.category_id -> category.id`，删除分类时器械分类置空。

#### `equipment`

字段包括：

- 基础信息：`id`、`category_id`、`name`、`brand`、`model`、`description`
- 价格：`daily_price`、`deposit`
- 库存：`stock`、`available_stock`
- 图片：`images`，JSON 数组
- 状态：`enum('ON_SALE','OFF_SALE','MAINTENANCE')`
- 时间：`created_at`、`updated_at`

当前迁移后 `available_stock` 表示时段容量上限，而不是实时可租库存。前端仍以“库存”展示，语义容易混淆。

#### `equipment_image`

字段包括 `id`、`equipment_id`、`url`、`sort`、`created_at`。

关系：

- `equipment_id -> equipment.id ON DELETE CASCADE`

#### `order`

字段包括：

- `id`、`order_no`、`user_id`
- `total_amount`、`deposit_amount`、`discount_amount`、`actual_amount`
- `status`：`PENDING / PAID / RENTING / COMPLETED / CANCELLED / OVERDUE`
- `start_time`、`end_time`、`remark`
- `created_at`、`updated_at`

唯一约束：

- `order_no` 唯一

关系：

- `user_id -> user.id`

#### `order_item`

字段包括：

- `order_id`
- `resource_type`、`resource_id`、`resource_name`
- 兼容字段：`equipment_id`、`equipment_name`
- 价格快照：`daily_price`、`deposit`、`quantity`、`subtotal`

关系：

- `order_id -> order.id ON DELETE CASCADE`
- `equipment_id -> equipment.id`，器材条目使用，人员条目为空

注意：

- `resource_type + resource_id` 是多态资源引用，没有外键约束。
- 人员被物理删除后，历史订单只能依赖 `resource_name` 快照。

#### `schedule`

字段包括：

- `equipment_id`
- `resource_type`、`resource_id`、`quantity`
- `order_id`
- `start_time`、`end_time`
- `status`：`BOOKED / ACTIVE / COMPLETED / CANCELLED`
- `created_at`

关系：

- `order_id -> order.id ON DELETE CASCADE`
- `equipment_id -> equipment.id`，人员档期为空

索引：

- `idx_schedule_resource_period(resource_type, resource_id, status, start_time, end_time)`
- `idx_equipment_time(equipment_id, start_time, end_time)`

该表是库存和人员独占预约的核心表。

#### `maintenance_record`

字段包括：

- `equipment_id`
- `type`：`DAMAGE / REPAIR / INSPECTION`
- `description`、`cost`
- `status`：`PENDING / IN_PROGRESS / COMPLETED`
- `created_by`、`created_at`

关系：

- `equipment_id -> equipment.id`
- `created_by -> user.id`

#### `photographer` / `makeup_artist`

两张表结构基本一致：

- `id`、`name`、`avatar`、`description`
- `daily_price`、`deposit`
- `status`：`AVAILABLE / UNAVAILABLE`
- `created_at`、`updated_at`

这两张表由 `20261208_resource_booking.sql` 创建。

#### `sys_config`

字段包括 `id`、`config_key`、`config_value`、`remark`、`created_at`。

当前存在押金比例、逾期日租金倍数、最大租赁天数三项配置，但 Java 代码没有读取该表，说明配置并未真正接入业务。

### 3.3 迁移与初始化状态

当前数据库已体现资源预约迁移：

- `order_item` 已有 `resource_type`、`resource_id`、`resource_name`。
- `schedule` 已有 `resource_type`、`resource_id`、`quantity`。
- `photographer`、`makeup_artist` 已创建并插入演示数据。
- `equipment.available_stock` 已恢复为与 `stock` 一致。

但仓库仍存在明显工程缺口：

1. 没有完整基础建表脚本，新环境无法只靠仓库 SQL 从零初始化数据库。
2. 迁移脚本未接入 Flyway/Liquibase，只能人工执行。
3. 迁移脚本不可重复执行，重复运行会因字段或索引已存在而失败。
4. 没有迁移版本记录表、回滚脚本和迁移验证 SQL。
5. `resource_type + resource_id` 是多态引用，缺少数据库级参照完整性。

## 4. 当前未完成的功能

| 优先级 | 功能 | 当前状态 | 影响 |
| --- | --- | --- | --- |
| 高 | 完整基础数据库脚本 | 仓库只有增量迁移和人员种子脚本 | 新环境难以稳定启动 |
| 高 | 订单明细查询与订单详情页 | 后端只有订单主表列表，前端只显示金额和状态 | 管理员审批时看不到订单内容 |
| 高 | 混合资源下单 UI | 后端支持一个订单包含多种资源，前端只能从单个详情页下单 | 核心卖点无法演示 |
| 高 | 可用档期/冲突日历 | 后端只在下单时校验，前端没有可用性查询 | 用户无法提前判断哪些时段可约 |
| 高 | 端到端核心链路验收 | 文档明确尚未完成 | 登录、下单、审批、取消、归还链路缺少证据 |
| 高 | 并发预约测试 | 有行锁设计，但没有并发自动化验证 | 无法证明不会超卖或重复接单 |
| 中 | 真实支付与退款 | `PAID` 由管理员审批触发 | 订单金额语义和商业流程不完整 |
| 中 | 器材和分类后台 CRUD | 只有器材状态切换和图片上传 | 不能从管理端新增、编辑器材或维护分类 |
| 中 | 管理员用户管理页面 | 只有后端分页查询接口 | 课程/答辩演示深度不足 |
| 中 | 人员头像上传 | 后台只录入头像 URL | 上传能力不完整 |
| 中 | 维保与器材状态联动 | 维保记录独立流转 | 创建维修时不会自动标记器材维修，完成后不会自动恢复 |
| 中 | 桌面和移动端视觉验收 | 文档明确尚未完成 | 响应式布局存在风险 |
| 低 | API 文档 | 未接入 OpenAPI/Swagger | 联调和求职展示成本较高 |
| 低 | 部署与环境自动化 | 只有 CI 构建/测试 | 没有容器化、部署脚本或环境检查 |

## 5. 潜在 Bug 与技术债务

### 5.1 高优先级问题

#### P0-1：生产环境前端 history 路由不可直接访问

前端使用 `createWebHistory()`，但后端安全配置只放行 `/`、`/index.html` 和静态资源，其他路径落入 `anyRequest().authenticated()`。浏览器直接访问前端路由不会携带 JWT 请求头，因此会被拦截。后端静态资源处理也没有配置 SPA fallback。

相关代码：

- `backend/src/main/java/com/photography/rental/config/SecurityConfig.java:78`
- `backend/src/main/java/com/photography/rental/config/SecurityConfig.java:82`
- `backend/src/main/java/com/photography/rental/config/WebConfig.java:27`

实测：

```text
GET /               -> HTTP 200
GET /index.html     -> HTTP 200
GET /home           -> HTTP 403
GET /admin/orders   -> HTTP 403
```

影响：生产演示时刷新页面、复制链接或直接访问业务页面会失败。

#### P0-2：HTTP 状态码与业务错误契约不一致

全局异常处理器把业务异常、校验异常和未知异常都包装成 `Result`，但没有设置 HTTP 状态码，因此客户端收到的是 HTTP 200。Spring Security 的未登录、无效 Token 和无权限请求则返回 HTTP 403，且没有统一 JSON 响应体。

相关代码：

- `backend/src/main/java/com/photography/rental/common/GlobalExceptionHandler.java:21`
- `backend/src/main/java/com/photography/rental/common/GlobalExceptionHandler.java:31`
- `backend/src/main/java/com/photography/rental/common/GlobalExceptionHandler.java:45`

实测：

```text
GET /api/equipment/999999       -> body code 404，但 HTTP 200
POST /api/auth/login 密码错误   -> body code 401，但 HTTP 200
GET /api/admin/dashboard 未登录 -> HTTP 403，空响应
GET /api/orders/my 无效 Token   -> HTTP 403，空响应
```

影响：Axios 拦截器无法可靠区分网络错误、鉴权错误和业务错误；前端提示重复或错误；调用方和测试工具会误判接口成功。

#### P0-3：注册接口缺少后端参数校验

`AuthController.register` 使用 `@Valid` 校验 `User` 实体，但 `User` 实体没有字段约束。服务层直接对密码进行 BCrypt 编码，再保存用户。

相关代码：

- `backend/src/main/java/com/photography/rental/controller/AuthController.java:24`
- `backend/src/main/java/com/photography/rental/service/UserService.java:62`
- `backend/src/main/java/com/photography/rental/entity/User.java`

实测：

```text
空用户名 + 非空密码 -> 注册成功
非空用户名 + 空密码 -> 密码被 BCrypt 编码后保存，注册成功
```

影响：会写入无效账号，违反业务数据完整性。审计探测产生的临时用户已按 ID 和用户名精确删除，数据库恢复到审计前的 3 条用户记录。

#### P0-4：订单明细没有可用的查询接口和详情页面

后端订单接口只有创建、取消、归还和“我的订单”列表；管理端订单接口只有列表、审批和拒绝。`order_item` 表有明细数据，但 API 不返回订单项，前端也不展示订单项。

相关代码：

- `backend/src/main/java/com/photography/rental/controller/OrderController.java:33`
- `backend/src/main/java/com/photography/rental/controller/OrderController.java:52`
- `backend/src/main/java/com/photography/rental/controller/AdminController.java:70`
- `frontend/src/views/admin/OrderManage.vue:21`

影响：管理员无法在审批前确认订单包含的器材、摄影师、化妆师和数量，这是核心业务闭环缺失。

### 5.2 中优先级问题

#### P1-1：已支付订单在前端无法取消

后端允许取消 `PENDING` 或开始时间之前的 `PAID` 订单，但前端只在状态为 `PENDING` 时显示取消按钮。

相关代码：

- `backend/src/main/java/com/photography/rental/service/OrderService.java:216`
- `frontend/src/views/Orders.vue:45`

影响：合法业务能力无法通过前端使用。

#### P1-2：人员可被物理删除，未检查有效档期和历史订单

摄影师和化妆师删除直接调用 `removeById`，没有检查是否存在 `BOOKED/ACTIVE` 档期或历史订单。

相关代码：

- `backend/src/main/java/com/photography/rental/service/PhotographerService.java:54`
- `backend/src/main/java/com/photography/rental/service/MakeupArtistService.java:54`

影响：删除正在被预约的人员后，档期仍占用资源 ID，但人员资料消失；历史订单只能依赖名称快照。

#### P1-3：收入趋势把押金算作租金收入

收入趋势 SQL 汇总 `actual_amount`，而 `actual_amount = total_amount + deposit_amount`。押金属于可退款项，不应直接作为租金收入统计。

相关代码：

- `backend/src/main/java/com/photography/rental/mapper/OrderMapper.java:16`

影响：图表“近 7 天租金收入趋势”会高估收入。

#### P1-4：多资源订单存在潜在死锁风险

创建订单时按请求条目顺序逐个锁定器材或人员行。如果两个订单以不同顺序锁定相同多个资源，可能形成数据库死锁；当前没有统一排序锁资源，也没有死锁重试策略。

相关代码：

- `backend/src/main/java/com/photography/rental/service/OrderService.java:72`
- `backend/src/main/java/com/photography/rental/service/OrderService.java:359`

影响：高并发混合订单下可能偶发事务失败。

#### P1-5：计费天数规则过于简单

当前计费逻辑为：

```text
ChronoUnit.DAYS.between(start, end) + 1
```

同一天内 1 小时按 1 天计费；跨过一个自然日边界即使只有 1 小时也算 2 天。规则没有文档化，也没有使用 `sys_config.max_rent_days`。

相关代码：

- `backend/src/main/java/com/photography/rental/service/OrderService.java:365`

影响：跨日、短时租赁和最长租期场景会产生争议。

#### P1-6：器材列表分类与关键词不能组合筛选

器材列表接口在有关键词时只调用 `searchByName`，忽略 `categoryId`；只有无关键词时才按分类查询。

相关代码：

- `backend/src/main/java/com/photography/rental/service/EquipmentService.java:20`
- `backend/src/main/java/com/photography/rental/service/EquipmentService.java:28`

影响：前端同时选择分类和输入关键词时，结果不符合用户预期。

#### P1-7：前端错误提示可能重复且不准确

Axios 响应拦截器在业务 `code != 200` 时先弹出真实错误消息，再以普通 `Error` 拒绝 Promise。页面组件捕获后继续读取 `error.response?.data?.message`，通常拿不到原始消息，于是再弹一次通用错误。

相关代码：

- `frontend/src/api/request.js:28`
- `frontend/src/api/request.js:29`
- `frontend/src/views/Orders.vue:149`
- `frontend/src/views/admin/PersonnelManage.vue:276`

影响：用户可能连续看到两条消息，第一条准确、第二条泛化。

#### P1-8：管理端看板失败时可能永久 loading

`Dashboard.vue` 的 `onMounted` 没有 `try/finally`，请求失败时 `loading` 不会复位。

相关代码：

- `frontend/src/views/admin/Dashboard.vue:111`

影响：Token 过期或接口异常时，页面可能一直显示加载状态。

#### P1-9：维保记录不联动器材状态

创建维保记录不会自动把器材状态改为 `MAINTENANCE`，维保完成也不会自动恢复 `ON_SALE`。管理员需要手工切换状态，流程容易漏操作。

相关代码：

- `backend/src/main/java/com/photography/rental/service/MaintenanceRecordService.java:41`
- `backend/src/main/java/com/photography/rental/service/MaintenanceRecordService.java:61`

### 5.3 低优先级技术债务

| 问题 | 说明 |
| --- | --- |
| Redis 依赖未使用 | 引入 Spring Data Redis 和配置，但业务没有实际缓存 |
| 上传文件可能成为孤儿 | 文件先落盘，数据库关联失败时不会删除已写文件 |
| 人员列表不展示不可预约人员 | 公开列表只返回 `AVAILABLE`，前端“暂不可约”状态卡片基本不会出现 |
| 图片 JSON 与图片表排序不一致 | JSON 新图插到首位，`equipment_image.sort` 却按末尾递增 |
| `equipment.available_stock` 语义易混淆 | 迁移后是时段容量，字段名和前端“库存”文案仍像实时可租数 |
| 前端页面过大 | `PersonnelManage.vue` 约 457 行，多个表格状态映射和深色样式重复 |
| 前端无 lint/typecheck | 只有构建，没有 ESLint、TypeScript 或单元测试 |
| 图表依赖偏重 | 直接全量引入 `echarts`，构建出 1.12 MB 图表 chunk |
| 页面标题不完整 | `frontend/index.html` 标题仍为 `frontend`，语言标记为 `en` |
| Element Plus 本地化不完整 | `locale: undefined`，中文业务界面中日期组件可能出现默认英文 |
| 日志打印 SQL | `StdOutImpl` 适合开发，生产会产生噪声和潜在敏感信息 |
| 默认数据库密码 | `application.yml` 默认密码为 `123456`，生产必须强制环境变量 |
| JWT 存储在 localStorage | 常见方案，但需要重视 XSS 防护、Token 失效和刷新机制 |
| 缺少 API 文档 | 前后端契约主要靠代码和 README 维护 |
| Git 工作区未整理 | 当前大量关键改动仍是未提交状态，影响作品可复现性 |

## 6. 测试与验证记录

### 6.1 已执行验证

| 验证项 | 结果 |
| --- | --- |
| `mvn -B test` | 通过，5 个测试，0 失败 |
| `npm run build` | 通过 |
| Spring Boot 启动 | 通过，连接本机 MySQL 成功 |
| 公开器材接口 | HTTP 200，返回 8 个器材 |
| 公开摄影师接口 | HTTP 200，返回 2 个摄影师 |
| 公开化妆师接口 | HTTP 200，返回 3 个化妆师 |
| MySQL 迁移状态 | `order_item`、`schedule` 资源字段已存在 |
| 数据库数据一致性 | 当前无人员档期，现有档期均为器材资源 |

### 6.2 当前测试覆盖不足

现有测试只有：

- `ImageUploadValidatorTest`
- `PageResultTest`

缺少：

- 订单创建事务测试
- 多库存累计和库存不足测试
- 同一器材重复条目累计测试
- 人员独占冲突测试
- 取消、拒绝、归还后的档期状态测试
- 并发下单和行锁测试
- 注册参数校验测试
- JWT 过滤器和权限测试
- 全局异常 HTTP 状态测试
- 数据库迁移测试
- 前端核心流程组件测试或 E2E 测试

## 7. 是否适合用于求职简历

### 7.1 总体评价

适合，但需要准确包装。

适合的方向：

- 初级 Java 后端工程师
- Java 全栈工程师
- 毕业设计/课程项目
- 校招或 1-3 年经验岗位中的项目展示

不适合的表述：

- “生产级租赁平台”
- “高并发订单系统”
- “完整支付与退款闭环”
- “具备完整自动化测试和部署体系”

更合适的表述：

- “基于 Spring Boot + Vue 3 的摄影资源租赁与预约管理系统”
- “实现了器材多库存时段占用和人员独占档期预约”
- “使用事务与数据库行锁处理预约创建中的资源一致性”
- “实现了 JWT 无状态鉴权、RBAC、分页查询、图片上传和后台数据看板”

### 7.2 简历亮点

可以重点写的技术点：

1. 统一资源预约模型  
   将器材、摄影师、化妆师抽象为 `resourceType + resourceId`，订单明细和档期共用同一资源标识，避免不同资源主键冲突。

2. 多库存时段校验  
   器材档期按 `quantity` 汇总占用，使用重叠区间判断实现按时段容量预约，而不是简单扣减 `availableStock`。

3. 事务与并发控制  
   创建订单在事务内完成资源校验、订单保存、明细保存和档期创建；使用 `SELECT ... FOR UPDATE` 锁定器材或人员行，降低并发超卖和重复接单风险。

4. 订单状态机与定时任务  
   实现 `PENDING -> PAID -> RENTING -> COMPLETED` 及 `OVERDUE`、`CANCELLED` 分支，并通过定时任务推进订单和档期状态。

5. JWT 鉴权与角色控制  
   使用 Spring Security、JWT 和数据库用户状态校验实现无状态认证，并对管理端接口做管理员角色限制。

6. 前后端工程化  
   使用 Vue Router、Pinia、Axios 拦截器、Element Plus 管理表格和 ECharts 数据看板；配置 GitHub Actions 执行后端测试和前端构建。

### 7.3 投递前建议完成的收尾

按收益排序：

1. 修复前端 history 路由 403 和 SPA fallback。
2. 统一 HTTP 状态码、鉴权错误 JSON 和前端错误处理。
3. 补齐注册 DTO/实体校验。
4. 增加订单详情接口、订单明细返回和管理端订单详情。
5. 增加核心业务自动化测试和至少一组并发测试。
6. 提交完整基础建表脚本，接入 Flyway 或至少提供可重复初始化脚本。
7. 补齐前端 mixed order/档期可用性展示，或者明确不把它作为已完成功能。
8. 整理 Git 工作区，提交当前改造，补充演示账号、截图和验收记录。

## 8. 最终判断

这个项目不是“空壳 CRUD”。它已经有资源预约建模、订单事务、库存容量、人员独占、JWT、后台看板、维保和文件上传等较完整的业务结构，适合作为求职项目的基础。

但它目前更像“有技术设计意识的课程/毕设项目”，还不是“可以直接作为商业化系统展示的成品”。如果能完成报告中 P0 和 P1 中的关键收尾，尤其是静态路由、错误契约、注册校验、订单详情和自动化测试，它的简历价值和答辩说服力会明显提升。
