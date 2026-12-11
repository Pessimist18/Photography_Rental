# Phase 6.3.0 环境审计报告（只读）

> 审计日期：2026-12-10
> 审计范围：仅读取信息。未修改任何代码、配置或数据库，未执行任何 Git 写操作（无 add / commit / stash / reset / clean / restore）。
> 本报告为 Phase 6.3.0 唯一新增文件。
> 敏感信息说明：数据库密码与 JWT Secret 原文一律不在本报告中出现。

## 1. Git 工作区状态记录（保护基线）

| 项目 | 状态 |
|---|---|
| 当前分支 | `main` |
| HEAD 提交 | `5a82eee unversioned files push` |
| Modified 文件 | 48 个 |
| Untracked 文件 | 57 个 |
| Staged 文件 | 0 个 |
| 变更总数 | 105 条（`git status --porcelain=v1`） |

关键目录文件数量（审计时快照）：

| 目录 | 文件数 |
|---|---|
| `frontend/src` | 36 |
| `backend/src/main/java` | 77 |
| `backend/src/main/resources` | 10 |
| `uploads` | 1 |
| `docs` | 6 |

以上历史修改与未跟踪文件全部原样保留，未做任何清理或覆盖。

## 2. 前端环境审计

### 2.1 工具链与启动

| 项目 | 结果 |
|---|---|
| Node.js | v24.16.0 |
| npm | 11.13.0 |
| 框架 | Vue 3.5.40 + Vite 8.2.0 + Element Plus 2.14.4 + Pinia 4.0.3 + axios 1.19.0 + vue-router 5.2.0 + echarts / vue-echarts |
| 启动命令 | `npm run dev`（Vite，端口 5173） |
| 构建 | `npm run build` / `npm run preview` |
| 单元测试 | `npm run test`（node --test） |
| E2E | `npm run test:e2e`（Playwright，testDir `e2e`，单 worker，baseURL `http://127.0.0.1:4173`，webServer 自动拉起 Vite dev） |

### 2.2 API 请求层（`frontend/src/api/request.js`）

- Axios 实例：`baseURL: '/api'`，`timeout: 10000`。
- Vite 代理：`/api` 与 `/uploads` 均代理到 `http://localhost:8080`，前端开发时无跨域问题。
- 请求拦截器：从 `localStorage` 读取 `token`，非 `/auth/` 请求自动附加 `Bearer` 头；登录请求显式传空 `Authorization`。
- 响应拦截器：`code === 200 || success === true` 视为成功；业务失败弹 `ElMessage` 并 reject。
- 401 处理：仅对"带 token 的受保护请求"清理本地登录态（token/userId/role/username/realName），广播 `auth-expired` 并跳转 `/login`；登录接口自身的 401 不会触发跳转，避免循环。
- 网络错误（无 response）提示"网络错误，请稍后重试"。

### 2.3 Token 存储与用户状态

- Token 存储：`localStorage`（key：`token`、`userId`、`role`、`username`、`realName`），非 Cookie。
- Pinia 用户状态（`store/user.js`）：初始化时从 localStorage 恢复；`isLogin = !!token`；`isAdmin = role === 'ADMIN'`；提供 `login / register / fetchUserInfo / logout`；监听 `auth-expired` 事件统一登出。

### 2.4 路由守卫（`router/index.js`）

- `requiresAuth`：未登录跳 `/login`（我的订单、订单详情）。
- `requiresAdmin`：未登录跳 `/login`；已登录非 ADMIN 跳 `/home`（管理后台全部页面）。
- 越权兜底依赖后端：前端守卫只是导航层，接口层权限由后端 `hasRole("ADMIN")` 强制。

### 2.5 E2E 与 Mock 配置

- `frontend/e2e/phase5.spec.js`（430 行）：通过 `page.route('**/api/**', ...)` 安装全量 API Mock（`installApiMocks`），未命中的路由执行 `route.fallback()` 直接放行。
- 结论：现有 E2E 是**纯 Mock 测试**，不能冒充真实联调结果；真实 API 测试需要独立测试文件/运行方式，且必须保留原 Mock 测试。
- `frontend/scripts/` 下为 Phase 6 视觉审计脚本（Playwright 截图类），与业务 Mock 无关。

## 3. 后端环境审计

### 3.1 工具链与启动

| 项目 | 结果 |
|---|---|
| Java | 17.0.12（LTS） |
| Maven | 3.8.1 |
| Spring Boot | 3.2.5（Web + Security + Validation + Data Redis） |
| 持久层 | MyBatis-Plus 3.5.5 + mysql-connector-j 8.3.0 |
| 认证 | jjwt 0.12.3 |
| 迁移 | Flyway Maven 插件 13.13.0（locations=`db/schema`，`cleanDisabled=true`，`validateMigrationNaming=true`） |
| 启动方式 | `mvn spring-boot:run`，默认 profile `dev`，端口 8080 |

### 3.2 配置结构（敏感值脱敏）

- `application.yml`：端口 8080；multipart 限 5MB/请求 6MB；Redis localhost（业务代码未实际使用，Lettuce 懒连接，Redis 未启动不阻断）；Jackson 日期 `yyyy-MM-dd HH:mm:ss`（Asia/Shanghai）；MyBatis-Plus 驼峰映射 + 逻辑删除字段 `deleted`；JWT 过期 24h；订单状态刷新 60s。
- `application-dev.yml`：数据源默认 `jdbc:mysql://localhost:3306/photography_rental`（可用 `DB_URL/DB_USERNAME/DB_PASSWORD` 环境变量覆盖）；密码默认值与**当前运行的 MySQL 实际凭据不一致**（实测 yml 默认值连接被拒，README 记录的本地约定凭据可连接，原文脱敏）；JWT secret 为本地开发专用值（生产由校验器拒绝）；上传目录 `../uploads/`；前端静态目录 `../frontend/dist/`；CORS 允许 `localhost:5173/5174` 与 `127.0.0.1:5173/5174`。
- `application-prod.yml`：全部凭据强制环境变量，`ProductionConfigurationValidator` 拒绝开发默认值；SQL 日志关闭。
- **不存在 `application-test.yml`**：测试库通过环境变量（`PHASE2/3/5_TEST_DB_URL` 等前缀约定）注入，测试类强制校验库名前缀。

### 3.3 安全与异常

- JWT 过滤器：读取 `Authorization: Bearer ...`，无 token 直接放行给 Spring Security 规则处理。
- 权限白名单（`SecurityConfig`）：`/api/auth/**`、GET `/api/categories/**`、GET `/api/equipment/**`、GET `/api/photographers/**`、GET `/api/makeup-artists/**`、`/uploads/**` 公开；`/api/admin/**` 与 `/api/upload` 要求 ADMIN；其余 `/api/**` 需认证；前端 history 路由 GET/HEAD 放行。
- CORS：`allowed-origin-patterns` 驱动，允许 GET/POST/PUT/DELETE/OPTIONS，`allowCredentials=true`。
- 统一响应：`Result{code, message, data, timestamp}`，成功 `code=200`。
- 全局异常（`GlobalExceptionHandler`）：业务异常按 code 映射 HTTP 状态；参数校验/绑定/缺参/请求体不可读→400；上传超限→400；数据库约束冲突→409（不泄露细节）；资源不存在→404；方法不支持→405；未知异常→500。

## 4. 数据库环境审计与安全确认

### 4.1 连接目标

| 项 | 结果 |
|---|---|
| MySQL 服务 | 本机 3306 运行中（版本 9.6.0） |
| dev 默认目标 | `localhost:3306/photography_rental`（业务/开发库） |
| 专用测试库 | 存在 9 个：`photography_rental_phase{2,3,4,5}_test_2026120{8,9}_*`（含 `phase5_test_20261209_final`） |

### 4.2 安全结论

- README 明确规定：**`photography_rental` 是业务库，测试禁止直连**；测试库名必须使用 `photography_rental_phase*_test_` 前缀。
- **本阶段未对任何数据库执行写入**；全部为 `SELECT`/元数据读取。
- ⚠️ 关键风险：后端 dev 默认配置直连业务库 `photography_rental`。进入 6.3.1 真实联调前，必须显式用 `DB_URL` 环境变量把后端指向新建/指定的专用测试库，否则启动默认配置即连接业务库。
- Flyway 迁移不随应用启动自动执行（仅 Maven 插件手动执行），启动后端不会改动 schema——这一点对联调安全有利。

### 4.3 库内结构（只读元数据）

业务库 `photography_rental`：12 张基础表——`category, equipment, equipment_image, user, order, order_item, schedule, photographer, makeup_artist, maintenance_record, sys_config, flyway_schema_history`。

Flyway 历史（业务库）：V2 以 baseline 方式登记（`existing_resource_booking_v2`，2026-12-10 成功）、V3 `personnel soft delete`（2026-12-10 成功）；V1 由 baseline 取代。最新迁移版本 **V3**，`db/schema` 下无未执行迁移。

最新 Phase 5 测试库 `photography_rental_phase5_test_20261209_final`：V1/V2/V3 全部成功，12 张表，结构完整，可作为 6.3.1 联调库参照（或按命名规范新建 phase6 专用库）。

### 4.4 核心表关系

- `equipment.category_id → category.id`（置空删除）；`equipment_image.equipment_id → equipment.id`（级联删除）。
- `order.user_id → user.id`；`order_item.order_id → order.id`（级联删除）；`order_item.equipment_id → equipment.id`。
- `maintenance_record.equipment_id → equipment.id`、`maintenance_record.created_by → user.id`。
- `schedule` 采用统一资源预约模型（`resource_type + resource_id`），人员删除为软删除（V3），历史预约引用得以保留。

## 5. API 对照矩阵

前端 `baseURL='/api'`，下表前端 API 已含 baseURL；后端接口为 Controller 实际注册路径。认证列为后端 Spring Security 实际要求。

### 5.1 认证与用户

| 前端 API | HTTP 方法 | 后端接口 | 认证要求 | 状态 |
|---|---|---|---|---|
| `/api/auth/login` | POST | `AuthController#login` | 公开 | 匹配 |
| `/api/auth/register` | POST | `AuthController#register` | 公开 | 匹配 |
| `/api/user/info` | GET | `UserController#getUserInfo` | 登录 | 匹配 |

### 5.2 分类与器材（C 端）

| 前端 API | HTTP 方法 | 后端接口 | 认证要求 | 状态 |
|---|---|---|---|---|
| `/api/categories/list` | GET | `CategoryController#list` | 公开 | 匹配 |
| `/api/equipment/list`（categoryId, keyword） | GET | `EquipmentController#list` | 公开 | 匹配 |
| `/api/equipment/{id}` | GET | `EquipmentController#getById` | 公开 | 匹配 |

### 5.3 人员服务（摄影师 / 化妆师）

| 前端 API | HTTP 方法 | 后端接口 | 认证要求 | 状态 |
|---|---|---|---|---|
| `/api/photographers/list`（keyword） | GET | `PhotographerController#list` | 公开 | 匹配 |
| `/api/photographers/{id}` | GET | `PhotographerController#getById` | 公开 | 匹配 |
| `/api/makeup-artists/list`（keyword） | GET | `MakeupArtistController#list` | 公开 | 匹配 |
| `/api/makeup-artists/{id}` | GET | `MakeupArtistController#getById` | 公开 | 匹配 |

### 5.4 订单

| 前端 API | HTTP 方法 | 后端接口 | 认证要求 | 状态 |
|---|---|---|---|---|
| `/api/orders/create` | POST | `OrderController#create`（@Valid） | 登录 | 匹配 |
| `/api/orders/cancel/{id}` | PUT | `OrderController#cancel` | 登录 | 匹配 |
| `/api/orders/complete/{id}` | PUT | `OrderController#complete` | 登录 | 匹配 |
| `/api/orders/my`（status, page, size） | GET | `OrderController#myOrders` | 登录 | 匹配 |
| `/api/orders/{id}` | GET | `OrderController#detail` | 登录 | 匹配 |

下单字段核对：前端提交 `startTime/endTime/remark/items[{resourceType, resourceId, quantity}]`，与后端 `OrderRequest`（统一资源模型，兼容旧 `equipmentId`）一致；时间格式前端 `YYYY-MM-DD HH:mm:ss` 与后端 `@JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")` 一致。

### 5.5 管理后台

| 前端 API | HTTP 方法 | 后端接口 | 认证要求 | 状态 |
|---|---|---|---|---|
| `/api/admin/dashboard` | GET | `AdminController#dashboard` | ADMIN | 匹配 |
| `/api/admin/equipment/list`（keyword, page, size） | GET | `AdminController#equipmentList` | ADMIN | 匹配 |
| `/api/admin/equipment` | POST | `AdminController#createEquipment` | ADMIN | 匹配 |
| `/api/admin/equipment/{id}` | PUT | `AdminController#updateEquipment` | ADMIN | 匹配 |
| `/api/admin/equipment/{id}/stock`（body `{stock}`） | PUT | `AdminController#adjustEquipmentStock`（StockAdjustmentRequest） | ADMIN | 匹配 |
| `/api/admin/equipment/status/{id}?status=` | PUT | `AdminController#updateEquipmentStatus`（@RequestParam） | ADMIN | 匹配 |
| `/api/admin/categories/list` | GET | `AdminController#categoryList` | ADMIN | 匹配 |
| `/api/admin/categories` | POST | `AdminController#createCategory` | ADMIN | 匹配 |
| `/api/admin/categories/{id}` | PUT | `AdminController#updateCategory` | ADMIN | 匹配 |
| `/api/admin/categories/{id}` | DELETE | `AdminController#deleteCategory` | ADMIN | 匹配 |
| `/api/admin/photographers/list` | GET | `AdminPhotographerController#list` | ADMIN | 匹配 |
| `/api/admin/photographers` | POST | `AdminPhotographerController#create` | ADMIN | 匹配 |
| `/api/admin/photographers/{id}` | PUT | `AdminPhotographerController#update` | ADMIN | 匹配 |
| `/api/admin/photographers/{id}` | DELETE | `AdminPhotographerController#delete` | ADMIN | 匹配 |
| `/api/admin/makeup-artists/list` | GET | `AdminMakeupArtistController#list` | ADMIN | 匹配 |
| `/api/admin/makeup-artists` | POST | `AdminMakeupArtistController#create` | ADMIN | 匹配 |
| `/api/admin/makeup-artists/{id}` | PUT | `AdminMakeupArtistController#update` | ADMIN | 匹配 |
| `/api/admin/makeup-artists/{id}` | DELETE | `AdminMakeupArtistController#delete` | ADMIN | 匹配 |
| `/api/admin/orders/list` | GET | `AdminController#orderList` | ADMIN | 匹配 |
| `/api/admin/users/list` | GET | `AdminController#userList` | ADMIN | ⚠️ 仅后端+API 定义，无页面调用 |
| `/api/admin/orders/approve/{id}` | PUT | `AdminController#approveOrder` | ADMIN | 匹配 |
| `/api/admin/orders/reject/{id}` | PUT | `AdminController#rejectOrder` | ADMIN | 匹配 |
| `/api/admin/orders/{id}` | GET | `AdminController#orderDetail` | ADMIN | 匹配 |
| `/api/admin/charts` | GET | `AdminController#charts` | ADMIN | 匹配 |
| `/api/admin/maintenance/list` | GET | `MaintenanceRecordController#list` | ADMIN | 匹配 |
| `/api/admin/maintenance/create` | POST | `MaintenanceRecordController#create` | ADMIN | 匹配 |
| `/api/admin/maintenance/status/{id}?status=` | PUT | `MaintenanceRecordController#updateStatus`（@RequestParam） | ADMIN | 匹配 |
| `/api/upload`（FormData） | POST | `FileUploadController#upload` | ADMIN | 匹配 |

### 5.6 差异清单（重点识别结果）

| 类型 | 条目 | 说明 |
|---|---|---|
| 后端存在、前端未调用 | `PUT /api/admin/equipment/images/{id}` | 更新器材图片 JSON 的独立接口；前端实际通过新增/编辑器材的整体请求携带图片，该接口目前无调用方，属冗余或预留接口，不影响现有功能 |
| 后端存在、前端定义但未使用 | `GET /api/admin/users/list` | API 层已封装，但前端没有"用户管理"页面调用它；如产品需要用户管理页则属缺口，否则为预留 |
| 前端存在、后端缺失 | 无 | 前端 45 个 API 定义全部有后端对应路由 |
| 请求参数 | 无不一致 | `status` 走 query、`stock` 走 JSON body、列表分页 `page/size`、时间格式 `yyyy-MM-dd HH:mm:ss` 均已逐项核对 |
| 响应结构 | 兼容 | 前端兼容 `code===200 || success===true`；后端固定返回 `Result{code,message,data,timestamp}`（无 `success` 字段，属前端遗留兼容逻辑，无副作用） |
| Mock 与真实 API | 结构一致 | E2E Mock 使用相同 `Result` 信封（`{code:200,...}`）与 URL 结构；但 Mock 覆盖面以 phase5 用例为准，不能替代真实联调 |

## 6. 当前运行状态与风险

| 风险 | 等级 | 说明 |
|---|---|---|
| 数据库目标不明确 | **高** | dev 默认配置直连业务库 `photography_rental`；6.3.1 必须显式指定专用测试库（沿用 `photography_rental_phase*_test_` 命名，建议新建 phase6 库），否则不得启动后端联调 |
| dev 密码默认值失配 | 中 | `application-dev.yml` 内置默认密码无法通过当前 MySQL 认证（README 记录的本地约定凭据可连接）；启动后端时必须用 `DB_PASSWORD` 环境变量覆盖，或经人工批准后修正 yml 默认值（本轮不改） |
| 前后端服务均未运行 | 低 | 8080/5173 当前无监听，仅 MySQL 在线；6.3.1 需按顺序拉起后端与前端 |
| E2E Mock 与真实联调混用风险 | 中 | `playwright.config.js` 的 webServer 与 phase5 Mock 绑定；真实 API 测试需独立 spec 且不带 `installApiMocks`，避免互相污染 |
| 冗余后端接口 | 低 | `equipment/images/{id}` 与 `admin/users/list` 无前端调用方；记录在案，不在本阶段处理 |

## 7. 结论：是否可以进入 Phase 6.3.1

**有条件可以。** 环境本体健康（工具链完整、前后端代码结构清晰、API 静态对照全部匹配、Flyway 状态干净、专用测试库体系完备），但进入 6.3.1 前必须满足以下前置条件：

1. **数据库安全**：新建或指定 `photography_rental_phase6_test_*` 专用测试库，用 `DB_URL/DB_USERNAME/DB_PASSWORD` 环境变量显式覆盖 dev 默认值；禁止直连业务库。
2. **迁移前置**：按 README 流程对新测试库执行 Flyway 建表（迁移不随启动自动执行），并用只读检查确认 V1–V3 全部成功。
3. **凭据来源**：明确后端启动所用 `DB_PASSWORD` 来源（环境变量优先）；`application-dev.yml` 默认密码失配问题留待人工决定是否修正。
4. **测试隔离**：真实 API 联调使用独立 E2E 文件/流程，原 Mock 测试保持原样可回归。

以上条件均需人工确认后，方可进入 Phase 6.3.1。
