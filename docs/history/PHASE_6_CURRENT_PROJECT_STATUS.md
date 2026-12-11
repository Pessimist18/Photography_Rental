# Phase 6 当前项目状态与技术审计

审计日期：2026-12-10  
审计范围：只读项目状态对接、源码/配置/Git/测试资产审计；不修改业务代码、不执行 Git 写操作、不连接数据库、不执行数据库写入、不重新运行会生成产物的测试。  
交付边界：本文件是本次审计唯一新增文件。所有结论均来自当前工作区实际文件；无法在本次只读审计中确认的内容标记为“待确认”。

## 1. 项目基本信息

| 项目 | 当前状态 | 证据来源 |
|---|---|---|
| 项目定位 | 摄影服务与器材租赁平台，包含器材租赁、摄影师预约、化妆师预约，以及用户端和管理端 | `frontend/src/router/index.js`、后端 Controller |
| 当前分支 | `main` | `git branch --show-current` |
| 当前 HEAD | `5a82eeeb7a46cd95ce676a10feccb628a92c47ea` | `git log -1 --format=%H` |
| HEAD 提交信息 | `unversioned files push` | `git log -1 --format=%s` |
| HEAD 提交时间 | 2026-12-08 20:30:40 +08:00 | `git log -1 --format=%cI` |
| 与远端关系 | `main` 领先 `origin/main` 2 个提交 | `git status --porcelain=v1 --branch` |
| 项目根目录 | `C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental` | 当前执行目录 |

## 2. 技术栈与实际版本

### 2.1 前端实际依赖

来源：`frontend/package.json`。

| 类别 | 依赖与版本 |
|---|---|
| 框架 | Vue `^3.5.40` |
| 构建 | Vite `^8.2.0`、`@vitejs/plugin-vue` `^6.0.8` |
| 路由 / 状态 | Vue Router `^5.2.0`、Pinia `^4.0.3` |
| UI / 图标 | Element Plus `^2.14.4`、`@element-plus/icons-vue` `^2.3.2` |
| 网络 | Axios `^1.19.0` |
| 图表 | ECharts `^6.1.0`、vue-echarts `^8.1.0` |
| 自动化测试 | `@playwright/test` `^1.65.2` |
| Node / npm 本机版本 | Node v24.16.0、npm 11.13.0 |

说明：以上依赖版本来自 manifest；本次未执行 `npm ci`、`npm test`、`npm run build` 或 `npm run test:e2e`，依赖树实际解析状态未重新确认。

### 2.2 后端实际依赖

来源：`backend/pom.xml`。

| 类别 | 版本 / 结论 |
|---|---|
| Java | `17.0.12`；`pom.xml` 要求 `<java.version>17</java.version>` |
| Spring Boot | `3.2.5` parent |
| Maven 本机版本 | Apache Maven 3.8.1 |
| MyBatis-Plus | `3.5.5` |
| JWT | jjwt `0.12.3` |
| MySQL driver | `com.mysql:mysql-connector-j` `8.3.0` |
| Flyway | Maven 插件 `13.13.0` |
| 其他 | Spring Web、Spring Security、Validation、Redis、Lombok、Spring Boot Test |

`backend/pom.xml` 只包含 Flyway Maven 插件，没有 Spring Boot Flyway 运行时 starter；应用启动不会自动迁移。该结论也与 `README.md` 和 `docs/DATABASE_MIGRATION_GUIDE.md` 一致。

## 3. 当前 Git 工作区状态

### 3.1 状态计数

以下计数在本报告创建前采集。

| 指标 | 数量 |
|---|---:|
| `git status --porcelain=v1` 总条目 | 107 |
| Modified 条目 | 48 |
| Untracked status 条目 | 59 |
| Untracked 实际文件 | 191 |
| Staged 条目 | 0 |

### 3.2 工作区保护情况

本次未执行 `git reset`、`git checkout --`、`git restore`、`git clean`、`git stash`、`git add`、`git commit` 或任何其他 Git 写操作。未清理 `uploads/`，未删除或覆盖历史文件。本报告创建前，107 个状态条目全部保持原状。

48 个 Modified 文件分组如下。

| 分组 | 文件 |
|---|---|
| 根目录 / CI / 配置 | `.github/workflows/ci.yml`、`.gitignore`、`README.md` |
| 后端构建与配置 | `backend/pom.xml`、`backend/src/main/resources/application.yml` |
| 后端 common | `GlobalExceptionHandler.java`、`JwtAuthenticationFilter.java`、`JwtUtils.java`、`Result.java` |
| 后端 config | `SecurityConfig.java`、`WebConfig.java` |
| 后端 controller | `AdminController.java`、`AuthController.java`、`EquipmentController.java`、`FileUploadController.java`、`OrderController.java`、`UserController.java` |
| 后端 entity / mapper | `entity/Order.java`、`CategoryMapper.java`、`OrderMapper.java`、`ScheduleMapper.java` |
| 后端 service | `CategoryService.java`、`EquipmentService.java`、`OrderService.java`、`ScheduleService.java`、`UserService.java` |
| 前端工程 | `frontend/package.json`、`frontend/package-lock.json` |
| 前端入口 / API / 状态 / 路由 | `frontend/src/main.js`、`frontend/src/api/index.js`、`frontend/src/api/request.js`、`frontend/src/store/user.js`、`frontend/src/router/index.js` |
| 前端全局样式 | `frontend/src/style.css` |
| 前端用户页面 | `Equipment.vue`、`EquipmentDetail.vue`、`Home.vue`、`Layout.vue`、`Login.vue`、`Orders.vue`、`PersonnelDetail.vue`、`PersonnelList.vue` |
| 前端管理页面 | `Charts.vue`、`Dashboard.vue`、`EquipmentManage.vue`、`MaintenanceManage.vue`、`OrderManage.vue`、`PersonnelManage.vue` |

Untracked 文件按顶层分组：

| 顶层 | 实际文件数 |
|---|---:|
| `frontend/` | 120 |
| `backend/` | 57 |
| `docs/` | 6 |
| 根目录历史报告 | 7 |
| `uploads/` | 1 |
| 合计 | 191 |

根目录 Untracked 历史报告包括：`PHASE_6_1_IMPLEMENTATION_REPORT.md`、`PHASE_6_2_FRONTEND_VISUAL_AUDIT.md`、`PHASE_6_2_IMPLEMENTATION_REPORT.md`、`PHASE_6_3_0_ENVIRONMENT_AUDIT.md`、`PHASE_6_FRONTEND_AUDIT.md`、`PHASE_6_HANDOVER_REPORT.md`、`PROJECT_ANALYSIS_REPORT.md`。

`uploads/` 当前只发现 `uploads/.gitkeep` 一个实际文件；`.gitignore` 忽略实际上传文件但保留 `.gitkeep`。未发现可清点的业务上传图片。

## 4. 项目目录结构

| 目录 | 当前状态 | 规模 / 说明 |
|---|---|---|
| `frontend/src` | Vue 3 应用 | 36 个源码文件 |
| `frontend/src/views` | 16 个页面组件 | 用户端 9 个 + 管理端 7 个 |
| `frontend/src/components` | 共享组件 | 6 个 `.vue` 组件 |
| `frontend/src/styles` | Design Tokens / 管理端样式 | `tokens.css`、`admin.css` |
| `frontend/src/api` | Axios 封装与 API 函数 | `index.js`、`request.js`、`requestError.js` 及单测 |
| `frontend/e2e` | Mock API Playwright 测试 | 1 个 spec |
| `frontend/scripts` | 视觉审计脚本 | Phase 6 与 Phase 6.2 各 1 个 |
| `frontend/visual-audit` | 视觉验收产物 | Phase 6.1 30 张 PNG；Phase 6.2 70 张 PNG |
| `backend/src/main/java` | Spring Boot 后端 | 77 个 Java 文件 |
| `backend/src/test/java` | 后端测试 | 23 个 Java 文件 |
| `backend/src/main/resources/db` | Flyway / 历史 SQL / 检查 SQL | 默认 Flyway 链 V1-V3 |
| `docs/` | 历史阶段与数据库迁移文档 | 6 个 Markdown 文件 |
| `uploads/` | 上传目录 | 当前只有 `.gitkeep` |

实际结构是仓库根目录下的 `frontend/` 与 `backend/` 双模块结构，不是 monorepo workspace 配置，也不是单目录混合工程。

## 5. 前端现状

### 5.1 路由与访问控制

来源：`frontend/src/router/index.js`。

- 业务路由 18 条：`/home`、`/equipment`、`/equipment/:id`、`/photographers`、`/photographers/:id`、`/makeup-artists`、`/makeup-artists/:id`、`/orders`、`/orders/:id`、`/admin`、`/admin/equipment`、`/admin/categories`、`/admin/photographers`、`/admin/makeup-artists`、`/admin/orders`、`/admin/orders/:id`、`/admin/charts`、`/admin/maintenance`。
- 另有 `/login`；`/` 重定向到 `/home`。
- `requiresAuth` 用于用户订单页面；`requiresAdmin` 用于管理端页面。
- 路由守卫只做前端体验控制，后端仍必须负责真实认证与授权。

### 5.2 API / Axios / Pinia

来源：`frontend/src/api/index.js`、`frontend/src/api/request.js`、`frontend/src/store/user.js`、`frontend/vite.config.js`。

- API 层导出 43 个函数。
- Axios `baseURL` 为 `/api`，超时 10 秒。
- Vite dev server 将 `/api` 与 `/uploads` 代理到 `http://localhost:8080`。
- 请求拦截器从 `localStorage` 读取 token，并对非 `/auth/` 请求附加 `Authorization: Bearer ...`。
- 响应层兼容 `code === 200` 或 `success === true`；当前后端实际返回 `code/message/data/timestamp`，没有 `success` 字段。
- 401 只在受保护请求上清理本地登录态并跳转登录页；登录接口本身不会触发跳转循环。
- Pinia 用户状态保存 token、userId、role、username、realName，并同步到 `localStorage`。

### 5.3 Phase 6.2 共享组件与样式使用情况

来源：`frontend/src/components`、`frontend/src/styles`、`frontend/src/main.js`、各页面 import。

| 资产 | 存在 | 当前使用 |
|---|---|---|
| `ResourceImage.vue` | 是 | `Home.vue`、`Equipment.vue`、`EquipmentDetail.vue`、`PersonnelList.vue`、`PersonnelDetail.vue` |
| `PriceDisplay.vue` | 是 | `Home.vue`、`Equipment.vue`、`EquipmentDetail.vue`、`PersonnelList.vue`、`PersonnelDetail.vue`、`Orders.vue` |
| `StatusTag.vue` | 是 | `Equipment.vue`、`PersonnelList.vue`、`PersonnelDetail.vue`、`Orders.vue`、`OrderDetail.vue`、`Dashboard.vue`、`OrderManage.vue`、`MaintenanceManage.vue` |
| `SectionHeader.vue` | 是 | 当前没有页面或组件直接引用 |
| `styles/tokens.css` | 是 | `frontend/src/main.js` 全局引入 |
| `styles/admin.css` | 是 | `frontend/src/main.js` 全局引入 |

另有 Phase 6.1 基础组件 `AppPage.vue` 和 `AsyncSection.vue`，已在多个用户端页面复用。

## 6. Phase 6.2 实际完成情况与历史摘要核对

| 历史摘要 | 当前仓库证据 | 核对结果 |
|---|---|---|
| 18 条业务路由视觉覆盖 | `frontend/src/router/index.js` 有 18 条业务路由 | 一致 |
| 16 个 Vue 页面 | `frontend/src/views` 实际有 16 个 `.vue` 页面 | 一致 |
| `ResourceImage`、`PriceDisplay`、`StatusTag`、`SectionHeader`、`styles/admin.css` 新增 | 五个文件均存在 | 一致；但 `SectionHeader` 当前无引用 |
| Design Tokens 存在 | `frontend/src/styles/tokens.css` 存在并由 `main.js` 引入 | 一致 |
| Phase 6.2 70 张截图 | `frontend/visual-audit/phase-6-2` 实际 70 张 PNG | 一致 |
| 截图有结构化检查结果 | `frontend/visual-audit/phase-6-2/visual-audit-results.json` 存在 | 一致 |
| 人工验收通过 | `PHASE_6_2_IMPLEMENTATION_REPORT.md` 记录为已验收 | 报告一致；本次未重新进行人工验收 |
| E2E 11/11 | 当前 `frontend/e2e/phase5.spec.js` 只有 10 个顶层 `test('...')` 声明 | **不一致，待确认历史结果来源** |
| `npm test` 8/8 | 当前 2 个单测文件共 8 个顶层 `test()` 断言 | 静态数量一致；本次未重跑 |
| 构建成功 | `PHASE_6_2_IMPLEMENTATION_REPORT.md` 有记录 | 本次未重跑，当前实际构建状态待确认 |

结论：Phase 6.2 的视觉、页面、共享资产和截图规模与历史摘要基本一致；但历史 11/11 E2E 结果无法由当前 spec 的静态用例数解释，必须视为差异记录，不能直接沿用为当前结论。

## 7. 后端现状

### 7.1 架构与核心能力

来源：`backend/src/main/java/com/photography/rental`。

- Spring Boot 3 + Spring Security + MyBatis-Plus。
- 分层为 `controller`、`service`、`mapper`、`entity`、`dto`、`config`、`common`。
- JWT 过滤器、认证入口、403 处理器、全局异常处理器齐全。
- 统一成功响应为 `Result<T>`：`code`、`message`、`data`、`timestamp`。
- 分页统一为 `PageResult<T>`：`records`、`total`、`page`、`size`。
- 生产配置校验器会拒绝缺少生产必需变量、开发默认数据库密码、开发默认 JWT secret、非法上传路径和非法 CORS 配置。本报告不输出具体默认值。

### 7.2 安全配置

来源：`backend/src/main/java/com/photography/rental/config/SecurityConfig.java`、`common/JwtAuthenticationFilter.java`、`common/RestAuthenticationEntryPoint.java`、`common/RestAccessDeniedHandler.java`。

- CSRF 关闭，无状态 Session。
- `/api/auth/**` 公开。
- 器材、分类、摄影师、化妆师的 `GET` 查询公开。
- `/uploads/**` 公开。
- `/api/admin/**` 需要 `ADMIN` 角色。
- `/api/upload` 需要 `ADMIN` 角色。
- 其余 `/api/**` 需要认证。
- 认证失败返回 401 JSON，授权失败返回 403 JSON。

### 7.3 三条业务线

来源：`OrderController.java`、`OrderService.java`、`ScheduleService.java`、`PhotographerService.java`、`MakeupArtistService.java`、`EquipmentService.java`。

| 业务线 | 当前实现 |
|---|---|
| 器材租赁 | 器材公开列表/详情；创建订单时校验上架状态、时间、容量，锁定器材并计算租金/押金；写入订单、订单快照和器材档期 |
| 摄影师预约 | 独立摄影师表、公开列表/详情；订单使用 `resourceType=PHOTOGRAPHER` 和 `resourceId`，数量固定 1，服务层检查档期冲突 |
| 化妆师预约 | 独立化妆师表、公开列表/详情；订单使用 `resourceType=MAKEUP_ARTIST` 和 `resourceId`，数量固定 1，服务层检查档期冲突 |

订单状态规则在 `common/OrderStatusRules.java` 中集中定义；用户取消仅限待审核，用户归还覆盖租赁中/逾期，管理员审批和拒绝仅限待审核。订单创建、审批拒绝、取消、归还都同步处理档期。

## 8. 前后端 API 对照

本表是静态契约审计，依据前端调用和后端 Controller/DTO/service 签名逐项核对；未发起真实 HTTP 请求。除特别说明外，所有响应均为 `Result<T>`。

| 业务模块 | 前端调用 | 后端接口 | 请求 / 参数 | 响应 | 认证 / 权限 | 一致性 |
|---|---|---|---|---|---|---|
| 登录 | `POST /auth/login` | `AuthController#login` | `LoginRequest`：username、password | `LoginResponse`：token、userId、username、role、realName | 公开 | 一致 |
| 注册 | `POST /auth/register` | `AuthController#register` | `RegisterRequest`：username、password、realName、phone、email | `Void` | 公开 | 一致；当前前端注册表单未展示 email 字段，但可传空/缺省 |
| 用户信息 | `GET /user/info` | `UserController#getUserInfo` | 无 body | `User`，password 置空 | 登录 | 一致 |
| 公共分类 | `GET /categories/list` | `CategoryController#list` | 无 | `List<Category>` | 公开 | 一致 |
| 器材列表 | `GET /equipment/list` | `EquipmentController#list` | `categoryId`、`keyword` 可选 | `List<Equipment>` | 公开 | 一致 |
| 器材详情 | `GET /equipment/{id}` | `EquipmentController#getById` | path id | `Equipment` | 公开 | 一致；前端依赖后端填充/保存的 `availableStock` |
| 器材租赁 | `POST /orders/create` | `OrderController#create` | `OrderRequest`：startTime、endTime、remark、items；item 为 resourceType、resourceId、quantity | `Order` | 登录 | 一致；前端器材 payload 使用 `EQUIPMENT` + resourceId |
| 摄影师列表 / 详情 | `GET /photographers/list`、`GET /photographers/{id}` | `PhotographerController` | keyword 可选；path id | `List<Photographer>`、`Photographer` | 公开 | 一致 |
| 摄影师预约 | `POST /orders/create` | `OrderController#create` | item 为 `PHOTOGRAPHER`、resourceId、quantity=1 | `Order` | 登录 | 一致 |
| 化妆师列表 / 详情 | `GET /makeup-artists/list`、`GET /makeup-artists/{id}` | `MakeupArtistController` | keyword 可选；path id | `List<MakeupArtist>`、`MakeupArtist` | 公开 | 一致 |
| 化妆师预约 | `POST /orders/create` | `OrderController#create` | item 为 `MAKEUP_ARTIST`、resourceId、quantity=1 | `Order` | 登录 | 一致 |
| 用户订单列表 | `GET /orders/my` | `OrderController#myOrders` | `status` 可选、`page`、`size` | `PageResult<Order>` | 登录 | 一致 |
| 用户订单详情 | `GET /orders/{id}` | `OrderController#detail` | path id | `OrderDetailResponse` + items | 登录；服务层校验归属 | 一致 |
| 取消订单 | `PUT /orders/cancel/{id}` | `OrderController#cancel` | path id | `Void` | 登录；服务层校验归属与状态 | 一致 |
| 归还订单 | `PUT /orders/complete/{id}` | `OrderController#complete` | path id | `Void` | 登录；服务层校验归属与状态 | 一致 |
| 管理端器材 | `GET/POST/PUT /admin/equipment...`、`PUT /admin/equipment/{id}/stock`、`PUT /admin/equipment/status/{id}` | `AdminController` | list：page、size、keyword；create：`EquipmentCreateRequest`；update：`EquipmentUpdateRequest`；stock：`{stock}`；status：query status | 分页 / `Equipment` / `Void` | ADMIN | 一致 |
| 管理端分类 | `GET/POST/PUT/DELETE /admin/categories...` | `AdminController` | create/update 使用 `CategoryRequest`：name、icon、sort | list / 新建 / 更新分类 / `Void` | ADMIN | 一致 |
| 管理端摄影师 | `GET/POST/PUT/DELETE /admin/photographers...` | `AdminPhotographerController` | page、size、keyword；body 字段为 Photographer entity 字段 | 分页 / `Photographer` / `Void` | ADMIN | URL/字段一致；使用 service 层校验而非专用 DTO Bean Validation |
| 管理端化妆师 | `GET/POST/PUT/DELETE /admin/makeup-artists...` | `AdminMakeupArtistController` | page、size、keyword；body 字段为 MakeupArtist entity 字段 | 分页 / `MakeupArtist` / `Void` | ADMIN | URL/字段一致；使用 service 层校验而非专用 DTO Bean Validation |
| 管理端订单 | list/detail/approve/reject | `AdminController` | list：page、size、status；approve/reject/detail：path id | `PageResult<Order>`、`OrderDetailResponse`（admin 含 user）、`Void` | ADMIN | 一致 |
| 管理端用户 | `GET /admin/users/list` | `AdminController#userList` | page、size、keyword | `PageResult<User>`，password 置空 | ADMIN | 静态 API 一致；当前页面未直接调用 |
| 维保管理 | `GET/POST /admin/maintenance...`、`PUT /admin/maintenance/status/{id}` | `MaintenanceRecordController` | list：equipmentId、status、page、size；create：equipmentId、type、description、cost；status：query status | 分页 / `MaintenanceRecord` / `Void` | ADMIN | 一致；前端当前未传 equipmentId 过滤参数，后端可选 |
| 数据看板 | `GET /admin/dashboard` | `AdminController#dashboard` | 无 | map：totalOrders、totalEquipment、totalUsers、pendingOrders、recentOrders | ADMIN | 与前端读取字段一致 |
| 数据图表 | `GET /admin/charts` | `AdminController#charts` | 无 | map：revenueTrend、revenueTrendScope、hotEquipment、orderStatus | ADMIN | 与前端读取字段一致 |
| 图片上传 | `POST /upload` | `FileUploadController#upload` | multipart：file、equipmentId | `String` URL | ADMIN | 一致；前端同时附加 file 与 equipmentId |

错误响应来源：`GlobalExceptionHandler.java`、`RestAuthenticationEntryPoint.java`、`RestAccessDeniedHandler.java`。业务错误、参数错误、404、409、上传超限、数据库冲突、方法不支持、未登录和无权限均返回统一 JSON 结构；前端 Axios 层读取 `message` 并统一提示。

后端还存在 `PUT /admin/equipment/images/{id}`，当前前端 API 层未直接调用；图片上传流程实际走 `POST /upload`。这是冗余/备用接口，不是当前主流程不一致。

## 9. 数据库环境风险

### 9.1 配置事实

来源：`backend/src/main/resources/application.yml`、`application-dev.yml`、`application-prod.yml`、`backend/src/main/resources/db/schema`、`docs/DATABASE_MIGRATION_GUIDE.md`。

- 默认 profile 是 `dev`。
- dev 默认 JDBC 指向本机 MySQL 3306 的 `photography_rental`。
- prod 的数据库 URL、用户名、密码、JWT secret 均要求环境变量，不能在无配置时安全启动。
- dev 配置存在字面本地便利值；本报告不输出具体密码或 secret。
- 上传目录默认指向 `../uploads/`；生产要求绝对路径并禁止路径穿越。
- dev/prod 配置区分存在；独立本地 dev-test profile 不存在。

### 9.2 迁移与核心表

来源：`backend/src/main/resources/db/schema/V1__initial_schema.sql`、`V2__resource_booking.sql`、`V3__personnel_soft_delete.sql`、CI 配置、数据库集成测试。

- 默认 Flyway 位置只使用 `db/schema`，版本链为 V1、V2、V3。
- V1 建立基础表：`user`、`category`、`equipment`、`equipment_image`、`order`、`order_item`、`schedule`、`maintenance_record`、`sys_config`。
- V2 将 `order_item` 和 `schedule` 扩展为多态资源模型，创建 `photographer`、`makeup_artist`。
- V3 为摄影师和化妆师增加逻辑删除。
- 核心业务表合计 11 张，另有 `flyway_schema_history`。
- `db/demo/V100__personnel_demo_seed.sql` 是可选演示数据，不在默认 Flyway 位置。
- `db/migration/20261208_resource_booking.sql` 和 `db/seed/20261208_personnel_seed.sql` 是历史文件，不是默认执行入口。
- CI 使用独立 MySQL service 和按 Phase 命名的隔离 schema；数据库集成测试会校验 schema 名称前缀并拒绝业务库。

### 9.3 本次数据库检查边界

本次没有连接 MySQL，没有执行 `SELECT DATABASE()`、Flyway、建库、迁移或任何数据写入。因此以下内容为待确认：

- 当前本机 MySQL 服务是否仍在运行。
- `photography_rental` 当前实际表数、迁移历史、数据量。
- 哪些历史 Phase 测试库仍然存在。
- 当前端口 8080、5173、6379 是否有服务监听。

`PHASE_6_3_0_ENVIRONMENT_AUDIT.md` 和 `PHASE_6_HANDOVER_REPORT.md` 记录了此前的本机环境检查结果，但那是历史证据，不应替代本次实时确认。

## 10. 自动化测试情况

| 测试层 | 当前静态资产 | 本次执行 | 结论 |
|---|---|---|---|
| 前端单元测试 | 2 个文件，8 个顶层 `test()` | 未执行 | 静态数量与历史 8/8 一致；当前通过状态待确认 |
| 前端 Mock E2E | `frontend/e2e/phase5.spec.js`，10 个顶层 `test('...')` | 未执行 | **与历史 11/11 数量不一致**；当前必须重跑确认 |
| 后端测试 | 23 个 Java 测试文件，包含单元、MockMvc、安全、上传、数据库集成测试 | 未执行 | 数据库测试受环境变量保护，不会默认连接业务库 |
| CI | `.github/workflows/ci.yml` 配置后端、隔离 MySQL 集成、前端单测/构建/E2E | 未触发 | 配置存在不等于当前 CI 通过 |
| 视觉审计 | Phase 6.1 30 张，Phase 6.2 70 张，JSON 结果存在 | 未重新截图 | 历史产物与规模一致，不代表当前运行结果 |

本次选择不执行测试，以避免生成 `dist/`、Playwright 报告或其他非报告文件修改。

## 11. 已知问题与差异

1. **E2E 用例数不一致**：历史报告和 README 写 11 条；当前 spec 静态声明 10 条。需要确认是否历史期间删除/合并了一条用例，或历史数字记录错误。在此之前，不能复述 11/11 为当前结论。
2. **SectionHeader 未接入**：Phase 6.2 摘要将其列为新增共享组件，文件存在，但当前没有页面引用。不阻断业务，但属于共享组件落地范围差异。
3. **Mock 测试边界**：Playwright 通过 API mock 拦截请求，只能验证前端交互和路由体验，不能证明真实后端联调、JWT、权限、事务或数据库一致性。
4. **当前真实环境未确认**：本次按只读要求未连接数据库、未启动服务、未监听端口；无法确认当前真实后端可运行。
5. **dev 本地默认凭据风险**：配置为本地开发提供默认数据库凭据和 JWT secret；生产校验器已拒绝这些默认值，但任何误用 prod profile 或漏配环境变量仍需要人工防线。
6. **人员管理入参无专用 DTO**：摄影师/化妆师 Controller 直接绑定 entity，service 层再做关键字段校验。当前前后端字段一致，但接口契约不如器材/分类的专用 DTO 显式。
7. **管理端存在未使用接口**：`PUT /admin/equipment/images/{id}` 和 `GET /admin/users/list` 的前端 API 已定义/后端已实现，但当前页面主流程未使用。

## 12. 后续阶段建议

1. 先人工确认当前 107 条历史状态是否应继续保留，并在进入任何修改/测试阶段前建立可恢复的基线记录。
2. 处理 11/11 与当前 10 条 E2E 的历史差异；优先重跑当前测试或明确修订文档，而不是按记忆继续沿用 11/11。
3. Phase 6.3 真实联调必须继续保留现有 Mock E2E，同时建立独立真实 API 测试入口，禁止 mock 与真实结果混报。
4. 启动后端前必须显式指向新的、命名隔离的测试 schema；先只读确认 `DATABASE()`，再允许测试写入。
5. 真实回归优先覆盖认证、JWT 过期、403、器材租赁、摄影师预约、化妆师预约、用户订单详情、管理员订单审批/拒绝、维保、统计和图片上传。
6. 将真实联调的数据库断言限制为专用测试库，禁止对 `photography_rental` 做写入。
7. Phase 6.4 以后再处理真实摄影素材、图片体验、独立 AdminLayout、移动端体验和无障碍细节。

## 13. 是否具备进入 Phase 6.3.0 的条件

结论：**有条件具备**。

- 具备的条件：项目结构完整，前后端核心业务代码存在，API 静态契约整体一致，安全边界明确，已有单元、集成、Mock E2E 和视觉审计资产；Phase 6.2 主要交付物与历史摘要一致。
- 阻碍无条件进入的条件：工作区包含 107 条状态、191 个 untracked 文件且未提交；历史 E2E 数字与当前 spec 不一致；当前数据库/服务/端口状态未实时确认。
- 建议进入方式：Phase 6.3.0 只做环境与测试方案确认，等待人工确认测试库、凭据来源、端口和回滚边界后，才进入 Phase 6.3.2 真实 API 联调。不要在本次审计之后自动启动服务或连接数据库。

## 附录：证据来源索引

- Git：`git status --porcelain=v1 --branch`、`git log -1`、`git ls-files --others --exclude-standard`。
- 前端：`frontend/package.json`、`frontend/vite.config.js`、`frontend/playwright.config.js`、`frontend/src/router/index.js`、`frontend/src/api/index.js`、`frontend/src/api/request.js`、`frontend/src/store/user.js`、`frontend/src/main.js`、`frontend/src/views`、`frontend/src/components`、`frontend/src/styles`、`frontend/e2e`、`frontend/visual-audit/phase-6-2`。
- 后端：`backend/pom.xml`、`backend/src/main/resources/application*.yml`、`backend/src/main/resources/db`、Controller/DTO/Service/Config/Common 源码、`backend/src/test/java`。
- 文档：`README.md`、`docs/DATABASE_MIGRATION_GUIDE.md`、`docs/DEVELOPMENT_BASELINE.md`、`PHASE_6_1_IMPLEMENTATION_REPORT.md`、`PHASE_6_2_FRONTEND_VISUAL_AUDIT.md`、`PHASE_6_2_IMPLEMENTATION_REPORT.md`、`PHASE_6_3_0_ENVIRONMENT_AUDIT.md`、`PHASE_6_HANDOVER_REPORT.md`。
