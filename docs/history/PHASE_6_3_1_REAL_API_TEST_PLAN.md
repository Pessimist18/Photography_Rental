# Phase 6.3.1：真实 API 联调测试方案与测试资产固化

审计日期：2026-12-10（Asia/Shanghai）  
项目路径：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental`  
执行边界：只读源码/配置/SQL/文档/Git 元数据审计；唯一新增文件为本报告。未启动/停止任何服务，未连接数据库，未执行 SQL/Flyway，未运行任何测试，未执行 Git 写操作，未修改业务代码、配置或既有文件。

## 1. 执行摘要

1. 已按当前源码完成后端审计：13 个 Controller、44 个真实 API 端点、11 个请求 DTO 类（另有 3 个实体/Map 直绑入口）、12 个 Service、10 个 Mapper、11 个 Entity、7 个 SQL 文件（默认迁移 3 个 + 非默认 4 个）。
2. 默认 Flyway 迁移链为 `V1 -> V2 -> V3`，共创建 11 张业务表；`sys_config` 建表但当前无 Entity/Mapper，属于未消费表。`db/migration`、`db/seed`、`db/demo`、`db/checks` 均不在默认迁移路径。
3. 订单状态与档期状态流已从 `OrderService`、`OrderStatusRules`、`ScheduleService`、`ScheduleMapper` 实际核实；器材为时段容量模型（不递减 `available_stock`），摄影师/化妆师为独占档期模型。
4. 共固化 118 条真实 API 测试用例：P0 63 条、P1 48 条、P2 7 条；另设计了独立 Playwright 真实 API 资产（只设计，不创建文件）。
5. 发现 10 项需要在测试中显式处理的行为/缺陷记录（详见第 13、27 节），最重要的三项：非在售器材/不可约人员下单当前返回 HTTP 500；公共详情接口不过滤上下架/可约状态；`equipment.images` 可被管理端写入任意字符串并导致后续上传 500。
6. 结论：满足进入 Phase 6.3.2 的文档化条件，但真实联调前必须完成第 28 节的人工确认项（专用库、凭据、进程、端口、清理授权）。

## 2. 执行边界和安全声明

| 项目 | 本轮执行情况 |
|---|---|
| Git 写操作 | 未执行 add/commit/push/reset/checkout/restore/clean/stash |
| 数据库 | 未连接 MySQL，未执行任何 SQL/Flyway，未创建/检查专用测试库是否存在 |
| 服务 | 未启动/停止/重启前后端，未复用 8080/5173 现有进程 |
| 测试 | 未执行 npm test/build/test:e2e、Maven test 或任何真实 API 调用 |
| 文件 | 唯一写入 `PHASE_6_3_1_REAL_API_TEST_PLAN.md`；写入前 `Test-Path` 返回 False |
| 敏感信息 | 不记录任何数据库密码、JWT secret 原文；文档中的密码均以运行时 secret 占位符表示 |
| 历史资产 | `frontend/e2e/phase5.spec.js`、全部历史报告、`uploads/`、既有 Modified/Untracked 文件均未改动 |

## 3. Git 基线与结束状态

阶段开始前快照：

| 指标 | 值 |
|---|---|
| 分支 | `main` |
| HEAD | `5a82eeeb7a46cd95ce676a10feccb628a92c47ea` |
| 与 origin/main | 领先 2，落后 0 |
| 总 status 条目 | 109 |
| Modified | 48 |
| Untracked status 条目 | 61 |
| Untracked 实际文件 | 193 |
| Staged | 0 |

与用户提供的参考基线（109/48/193/0、HEAD 一致、ahead 2）完全一致，无漂移。当前全部 Modified/Untracked 路径已在执行前完整枚举并留存。

阶段结束快照（写入本报告后重新采集）：

| 指标 | 值 | 与开始基线差异 |
|---|---|---|
| 分支 / HEAD | `main` / `5a82eeeb7a46cd95ce676a10feccb628a92c47ea` | 无变化 |
| 与 origin/main | 领先 2，落后 0 | 无变化 |
| 总 status 条目 | 110 | +1（本报告） |
| Modified | 48 | 无变化，全部保留 |
| Untracked status 条目 | 62 | +1（本报告） |
| Untracked 实际文件 | 194 | +1（本报告） |
| Staged | 0 | 无变化 |

阶段唯一新增文件：`PHASE_6_3_1_REAL_API_TEST_PLAN.md`。未执行任何 Git 写操作，未清理 `uploads/`，未覆盖或删除任何历史文件。

## 4. 当前项目结构

| 区域 | 当前实际内容 |
|---|---|
| 后端主代码 | `backend/src/main/java/com/photography/rental/` 下 Application 1、common 12、config 8、controller 13、dto 12、entity 11、mapper 10、service 12，共 79 个 Java 文件 |
| 后端资源 | `application.yml`（默认 profile dev，端口 8080）、`application-dev.yml`（默认指向业务库，可用 `DB_URL/DB_USERNAME/DB_PASSWORD` 覆盖）、`application-prod.yml`（强制环境变量）、`db/schema` 3 个默认迁移、`db/migration`/`db/seed`/`db/demo`/`db/checks` 共 4 个非默认 SQL |
| 前端 | Vue 3 + Vite 8 + Element Plus + Pinia + Axios；`vite.config.js` 将 `/api`、`/uploads` 代理到 `http://localhost:8080`（硬编码目标） |
| Playwright | `frontend/playwright.config.js`：testDir `./e2e`、单 worker、baseURL `http://127.0.0.1:4173`、webServer 以 `npm run dev -- --host 127.0.0.1 --port 4173` 拉起且 `reuseExistingServer: true` |
| Mock E2E | `frontend/e2e/phase5.spec.js` 共 11 个顶层 `test()`，全部通过 `installApiMocks(page)` 拦截 `**/api/**`，与真实后端无交互 |

## 5. Controller/API 路由清单

权限列说明：`公开`=SecurityConfig 白名单；`登录`=`/api/**` authenticated；`ADMIN`=`/api/admin/**` 或 `/api/upload` hasRole。除特别注明外，成功响应均为 HTTP 200 + `Result{code:200,message:"success",data:...,timestamp}`；分页包装为 `PageResult{records,total,page,size}`。引用路径前缀 `backend/src/main/java/com/photography/rental/` 简写为 `src/`。

| Controller | 方法 | 完整路径 | 入参 | 权限 | 成功 data | 关键异常/行为 | 调用 Service |
|---|---|---|---|---|---|---|---|
| `AuthController#login` | POST | `/api/auth/login` | `@Valid LoginRequest` | 公开 | `LoginResponse`（token/userId/username/role；realName 恒为 null） | 401 用户名或密码错误；403 账号禁用 | `UserService#login` |
| `AuthController#register` | POST | `/api/auth/register` | `@Valid RegisterRequest` | 公开 | null | 400 校验失败；409 用户名已存在（含 DuplicateKey 兜底） | `UserService#register` |
| `UserController#getUserInfo` | GET | `/api/user/info` | 无 | 登录 | `User` 实体（password 置 null，JSON 中仍含 `"password":null` 键） | 401 未登录；404 用户不存在 | `UserService` |
| `CategoryController#list` | GET | `/api/categories/list` | 无 | 公开(GET) | `List<Category>` 按 sort,id 排序 | 无业务异常 | `CategoryService#list` |
| `EquipmentController#list` | GET | `/api/equipment/list` | query `categoryId?`,`keyword?` | 公开(GET) | `List<Equipment>` 仅 ON_SALE；keyword 非空时走 `searchByName`（忽略 categoryId） | 无 | `EquipmentService` |
| `EquipmentController#getById` | GET | `/api/equipment/{id}` | path id | 公开(GET) | `Equipment` | 404 器材不存在；不校验 status（缺陷记录 D2） | `EquipmentService#getById` |
| `PhotographerController#list` | GET | `/api/photographers/list` | query `keyword?` | 公开(GET) | `List<Photographer>` 仅 AVAILABLE 且 deleted=0 | 无 | `PhotographerService#listAvailable` |
| `PhotographerController#getById` | GET | `/api/photographers/{id}` | path id | 公开(GET) | `Photographer` | 404 摄影师不存在；不校验 AVAILABLE（D2） | `PhotographerService#getById` |
| `MakeupArtistController#list` | GET | `/api/makeup-artists/list` | query `keyword?` | 公开(GET) | `List<MakeupArtist>` 仅 AVAILABLE | 无 | `MakeupArtistService#listAvailable` |
| `MakeupArtistController#getById` | GET | `/api/makeup-artists/{id}` | path id | 公开(GET) | `MakeupArtist` | 404 化妆师不存在；不校验 AVAILABLE（D2） | `MakeupArtistService#getById` |
| `OrderController#create` | POST | `/api/orders/create` | `@Valid OrderRequest` | 登录 | `Order`（PENDING） | 400 时间非法/资源缺失/数量非法；404 资源不存在；409 冲突；500 见 D1 | `OrderService#createOrder` |
| `OrderController#cancel` | PUT | `/api/orders/cancel/{id}` | path id | 登录 | null | 404 订单不存在；403 非属主；409 状态不允许 | `OrderService#cancelOrder` |
| `OrderController#complete` | PUT | `/api/orders/complete/{id}` | path id | 登录 | null | 404；403；409 非 RENTING/OVERDUE；该接口即用户归还（D 记录纠正） | `OrderService#completeOrder` |
| `OrderController#myOrders` | GET | `/api/orders/my` | query `status?`,`page`,`size` | 登录 | `PageResult<Order>` 仅当前用户 | size 截断 1..100 | `OrderService#getUserOrders` |
| `OrderController#detail` | GET | `/api/orders/{id}` | path id | 登录 | `OrderDetailResponse`（不含 user 摘要） | 404；403 非属主 | `OrderDetailService#getUserOrderDetail` |
| `AdminController#dashboard` | GET | `/api/admin/dashboard` | 无 | ADMIN | Map：totalOrders/totalEquipment/totalUsers/pendingOrders/recentOrders(10) | 只读 | `OrderService`/`EquipmentService`/`UserService` |
| `AdminController#equipmentList` | GET | `/api/admin/equipment/list` | query `page`,`size`,`keyword?` | ADMIN | `PageResult<Equipment>` 含全部状态 | size 截断 | `EquipmentService#getAdminPage` |
| `AdminController#updateEquipmentStatus` | PUT | `/api/admin/equipment/status/{id}` | path id + query `status` | ADMIN | null | 400 状态非法；404 | `EquipmentService#updateStatus` |
| `AdminController#createEquipment` | POST | `/api/admin/equipment` | `@Valid EquipmentCreateRequest` | ADMIN | `Equipment`（images=`[]`，stock=availableStock） | 400 校验；404 分类不存在 | `EquipmentService#createEquipment` |
| `AdminController#updateEquipment` | PUT | `/api/admin/equipment/{id}` | `@Valid EquipmentUpdateRequest` | ADMIN | `Equipment`；不改库存；status 缺省重置 ON_SALE（D9） | 400；404 | `EquipmentService#updateEquipment` |
| `AdminController#adjustEquipmentStock` | PUT | `/api/admin/equipment/{id}/stock` | `@Valid StockAdjustmentRequest` | ADMIN | `Equipment` | 409 低于占用峰值；行锁保护 | `EquipmentService#adjustStock` |
| `AdminController#categoryList` | GET | `/api/admin/categories/list` | 无 | ADMIN | `List<Category>` | 无 | `CategoryService#list` |
| `AdminController#createCategory` | POST | `/api/admin/categories` | `@Valid CategoryRequest` | ADMIN | `Category` | 400 校验；重名不拒绝（D6） | `CategoryService#createCategory` |
| `AdminController#updateCategory` | PUT | `/api/admin/categories/{id}` | `@Valid CategoryRequest` | ADMIN | `Category` | 400；404 | `CategoryService#updateCategory` |
| `AdminController#deleteCategory` | DELETE | `/api/admin/categories/{id}` | path id | ADMIN | null | 404；409 仍被器材引用 | `CategoryService#deleteCategory` |
| `AdminController#updateEquipmentImages` | PUT | `/api/admin/equipment/images/{id}` | body `{"images":"<任意字符串>"}` | ADMIN | null | 404 器材不存在；不校验 JSON（D3） | `EquipmentService#updateById` |
| `AdminController#orderList` | GET | `/api/admin/orders/list` | query `page`,`size`,`status?` | ADMIN | `PageResult<Order>` | size 截断 | `OrderService#getAdminPage` |
| `AdminController#orderDetail` | GET | `/api/admin/orders/{id}` | path id | ADMIN | `OrderDetailResponse` 含 `user` 摘要 | 404 | `OrderDetailService#getAdminOrderDetail` |
| `AdminController#approveOrder` | PUT | `/api/admin/orders/approve/{id}` | path id | ADMIN | null | 404；409 非 PENDING | `OrderService#approveOrder` |
| `AdminController#rejectOrder` | PUT | `/api/admin/orders/reject/{id}` | path id | ADMIN | null | 404；409 非 PENDING；档期 CANCELLED | `OrderService#rejectOrder` |
| `AdminController#userList` | GET | `/api/admin/users/list` | query `page`,`size`,`keyword?` | ADMIN | `PageResult<User>` password=null | 前端当前无页面调用 | `UserService#getAdminPage` |
| `AdminController#charts` | GET | `/api/admin/charts` | 无 | ADMIN | revenueTrend/revenueTrendScope/hotEquipment/orderStatus | 只读 | `OrderService` 统计查询 |
| `AdminPhotographerController#list` | GET | `/api/admin/photographers/list` | query `page`,`size`,`keyword?` | ADMIN | `PageResult<Photographer>` | size 截断 | `PhotographerService#getAdminPage` |
| `AdminPhotographerController#create` | POST | `/api/admin/photographers` | body=`Photographer` 实体直绑（无专用 DTO） | ADMIN | `Photographer` | 服务端校验 name/dailyPrice/deposit/status（见第 6 节） | `PhotographerService#create` |
| `AdminPhotographerController#update` | PUT | `/api/admin/photographers/{id}` | body=`Photographer` 实体直绑 | ADMIN | null | 404；null 字段不清空（D10） | `PhotographerService#update` |
| `AdminPhotographerController#delete` | DELETE | `/api/admin/photographers/{id}` | path id | ADMIN | null | 404；409 有未完成档期；逻辑删除 | `PhotographerService#delete` |
| `AdminMakeupArtistController` 四端点 | GET/POST/PUT/DELETE | `/api/admin/makeup-artists`、`/list`、`/{id}` | 同摄影师，实体独立 | ADMIN | 同摄影师结构 | 409 有未完成档期 | `MakeupArtistService` |
| `MaintenanceRecordController#list` | GET | `/api/admin/maintenance/list` | query `equipmentId?`,`status?`,`page`,`size` | ADMIN | `PageResult<MaintenanceRecord>` | size 截断 | `MaintenanceRecordService#getAdminPage` |
| `MaintenanceRecordController#create` | POST | `/api/admin/maintenance/create` | body=`MaintenanceRecord` 实体直绑 | ADMIN | `MaintenanceRecord`（status=PENDING） | 400 器材不存在/类型非法/负费用；description 为 NULL 时落库冲突 → HTTP 409（D5） | `MaintenanceRecordService#createRecord` |
| `MaintenanceRecordController#updateStatus` | PUT | `/api/admin/maintenance/status/{id}` | path id + query `status` | ADMIN | null | 404；400 非法迁移 | `MaintenanceRecordService#updateStatus` |
| `FileUploadController#upload` | POST | `/api/upload` | multipart `file` + `equipmentId` | ADMIN | `String`（`/uploads/<uuid>.<ext>`） | 400 空/超限/扩展名/文件头；404 器材不存在；失败补偿删除本文件 | `FileStorageService#store` + `FileUploadService#associateImage` |

Controller 实际清单（13 个，均以上表覆盖）：`AuthController`、`UserController`、`CategoryController`、`EquipmentController`、`PhotographerController`、`MakeupArtistController`、`OrderController`、`AdminController`、`AdminPhotographerController`、`AdminMakeupArtistController`、`MaintenanceRecordController`、`FileUploadController`。未发现其他业务 Controller；未发现方法级 `@PreAuthorize`，权限全部由 `SecurityConfig` 路径规则执行（`config/SecurityConfig.java:81-91`）。

## 6. DTO 请求字段清单

`@Valid` 触发情况：AuthController(login/register)、OrderController(create)、AdminController(器材新增/更新、库存调整、分类新增/更新) 均使用 `@Valid @RequestBody`。以下入口无 DTO 校验：摄影师/化妆师/维保实体直绑、`PUT /api/admin/equipment/images/{id}` 的 Map。

| DTO | 字段 | 类型 | 必填 | 校验/默认 | 备注 |
|---|---|---|---|---|---|
| `RegisterRequest` | username | String | 是 | `@NotBlank`、3-50 字符 | 服务层二次校验；trim 处理 |
| | password | String | 是 | `@NotBlank`、6-72 字符 | BCrypt 加密存储 |
| | realName | String | 否 | ≤50 字符 | trimToNull |
| | phone | String | 否 | `^$|^1[3-9]\d{9}$` | 空/null 合法 |
| | email | String | 否 | `@Email`、≤100 字符 | |
| `LoginRequest` | username | String | 是 | `@NotBlank` | |
| | password | String | 是 | `@NotBlank`、≥6 | |
| `OrderRequest` | startTime | LocalDateTime | 是 | `@NotNull`；`yyyy-MM-dd HH:mm:ss` | 必须>当前时间（`OrderService:56`） |
| | endTime | LocalDateTime | 是 | `@NotNull`；同格式 | 必须>startTime |
| | remark | String | 否 | 无长度校验 | DB VARCHAR(500)，超长→HTTP 409 数据冲突（D5） |
| | items | List<OrderItemRequest> | 是 | `@NotEmpty` | |
| | items[].resourceType | ResourceType 枚举 | 否 | EQUIPMENT/PHOTOGRAPHER/MAKEUP_ARTIST | 缺省时回退 equipmentId→EQUIPMENT |
| | items[].resourceId | Long | 条件 | 与 equipmentId 至少一个 | |
| | items[].equipmentId | Long | 条件 | 兼容旧前端 | |
| | items[].quantity | Integer | 否 | `@Min(1)`，默认 1 | 人员强制=1（`OrderService#resolveQuantity`） |
| `CategoryRequest` | name | String | 是 | `@NotBlank`、≤50 | trim |
| | icon | String | 否 | ≤50 | trim |
| | sort | Integer | 否 | `@Min(0)`；service 默认 0 | |
| `EquipmentCreateRequest` | categoryId | Long | 是 | `@NotNull`；需存在 | |
| | name | String | 是 | `@NotBlank`、≤100 | |
| | brand/model | String | 否 | ≤50/≤100 | |
| | description | String | 否 | ≤5000 | |
| | dailyPrice | BigDecimal | 是 | ≥0.01、整数 8 位小数 2 位 | |
| | deposit | BigDecimal | 是 | ≥0.00、同精度 | |
| | stock | Integer | 是 | ≥0 | 同步写入 availableStock |
| | status | String | 否 | `ON_SALE\|OFF_SALE\|MAINTENANCE` | 缺省 ON_SALE |
| `EquipmentUpdateRequest` | 同创建但无 stock | | categoryId/name/dailyPrice/deposit 必填 | status 缺省重置 ON_SALE（D9） | 库存只能走 `/stock` |
| `StockAdjustmentRequest` | stock | Integer | 是 | `@NotNull`、≥0 | 低于峰值 409 |
| `MaintenanceRecord`（直绑） | equipmentId | Long | 是 | service 校验存在；缺失→400 | |
| | type | String | 是 | DAMAGE/REPAIR/INSPECTION | |
| | description | String | 服务层未校验 | DB TEXT NOT NULL | NULL→HTTP 409（D5） |
| | cost | BigDecimal | 否 | ≥0；默认 0 | |
| `Photographer`/`MakeupArtist`（直绑） | name | String | 是 | service：非空；无长度校验 | DB VARCHAR(100)，超长→409 |
| | avatar | String | 否 | 无格式校验 | DB VARCHAR(500) |
| | description | String | 否 | 无 | TEXT |
| | dailyPrice | BigDecimal | 是 | ≥0 | |
| | deposit | BigDecimal | 否 | 默认 0 | |
| | status | String | 否 | AVAILABLE/UNAVAILABLE；创建缺省 AVAILABLE | 更新缺省不清空（D10） |
| 图片更新 body | images | Map<String,String> 的 `images` 值 | 否 | 无 JSON/URL 校验（D3） | 直接写入 equipment.images |

`LoginResponse`（响应 DTO）字段为 token/userId/username/role；`UserService#login` 从不设置 realName，因此登录响应 realName 恒为 null（D7）。`/api/user/info` 返回完整 User 实体（含 `"password":null` 键与 avatar/role/status，D8）。

## 7. Service 业务逻辑审计

审计覆盖 12 个 Service：`OrderService`、`OrderDetailService`、`OrderItemService`、`ScheduleService`、`EquipmentService`、`CategoryService`、`PhotographerService`、`MakeupArtistService`、`UserService`、`MaintenanceRecordService`、`FileUploadService`、`FileStorageService`。

### 7.1 器材租赁

| 问题 | 源码确认的答案 |
|---|---|
| 库存如何计算 | `equipment.available_stock ?? stock` 为时段容量上限（`OrderService#resolveEquipmentCapacity`）；`available_stock` 是容量语义，不是剩余计数 |
| 可用库存如何计算 | `SUM(schedule.quantity) WHERE resource_type='EQUIPMENT' AND status IN('BOOKED','ACTIVE') AND start_time < end AND end_time > start`（`ScheduleMapper#sumEquipmentOccupiedQuantity`） |
| 多订单重叠时段 | 允许重叠，只要 `已占用总量 + 本次数量 <= 容量`（`OrderService#validateEquipmentCapacities:351`） |
| 超容量返回 | HTTP 409 + `Result.code=409`，message 含资源名/剩余/需要数量 |
| 是否扣减 available_stock | 否。下单仅新增 BOOKED 档期；取消/拒绝→CANCELLED，归还→COMPLETED 释放占用 |
| 取消是否释放 | 是。`cancelOrder` 将订单 CANCELLED 且档期 `cancelSchedule`（`OrderService:188`） |
| 审批是否改库存 | 否。`approveOrder` 仅 PENDING→PAID，档期保持 BOOKED（`OrderService:227`） |
| 归还是否恢复 | 归还把订单→COMPLETED、档期→COMPLETED，占用释放；无库存字段回加 |
| 并发防超卖 | 事务内 `equipment SELECT ... FOR UPDATE` 行锁 + 容量校验 + 多资源按类型/ID 排序加锁（`EquipmentMapper`、`OrderService#lockResources:315`） |

### 7.2 摄影师预约

| 问题 | 确认结果 |
|---|---|
| quantity | 强制 1；非 1 返回 400（`OrderService#resolveQuantity`） |
| 冲突检测 | `countPersonnelConflicts`：同一 `PHOTOGRAPHER+id` 存在 BOOKED/ACTIVE 半开区间重叠即 409（`ScheduleMapper`） |
| 重叠订单 | 不允许；同订单重复同一人员也在 `normalizeItems` 拒绝 409 |
| 取消/拒绝/审批 | 取消与拒绝：订单 CANCELLED + 档期 CANCELLED；审批：订单 PAID、档期不变；到点由定时任务 BOOKED→ACTIVE |
| 删除保护 | 存在 BOOKED/ACTIVE 档期时 DELETE 返回 409；无档期时逻辑删除（`PhotographerService#delete`） |
| 不可约状态 | `UNAVAILABLE` 时下单当前抛单参 `BusinessException` → HTTP 500（缺陷 D1），message “xxx 当前不可预约” |

### 7.3 化妆师预约

`MakeupArtistService` 与 `PhotographerService` 代码结构逐行同构（75 行对 75 行），`OrderService` 走同一 `BookablePersonnel` 分支，`resourceTypeLockRank` 中 MAKEUP_ARTIST=2。已逐项核对：状态集合、冲突查询参数、删除保护、默认状态、更新空值语义均一致；但测试仍按独立资源类型独立执行（第 18 节），不共享订单数据。

### 7.4 订单与状态

- 状态集合：`PENDING/PAID/RENTING/COMPLETED/CANCELLED/OVERDUE`（`common/OrderStatusRules.java:8-13`）。
- 定时任务 `refreshRentalStatuses`（`OrderService:150`，间隔 `${ORDER_STATUS_REFRESH_INTERVAL:60000}`）：PAID 且 `start<=now` → RENTING（end 未过）或 OVERDUE（end 已过），并把档期 BOOKED→ACTIVE；RENTING 且 `end<now` → OVERDUE（档期保持 ACTIVE）。
- 用户取消仅 PENDING；PAID 返回 409 专用文案“已审批订单当前没有退款流程…”；其余状态 409（`OrderService:188-206`）。
- 用户归还 `/api/orders/complete/{id}` 仅 RENTING/OVERDUE → COMPLETED（`OrderService:209`），即用户发起归还，不是管理员终审。
- 管理员审批/拒绝仅 PENDING；拒绝释放档期（`OrderService:227/238`）。
- 状态更新使用 `UPDATE ... WHERE status=expected` 条件更新，失败统一 409“订单状态已变更”（`OrderMapper#updateStatusIfCurrent`）。
- 归属校验：取消/归还/用户详情均校验 `order.userId==currentUserId`，非属主 403；管理员越权由 SecurityConfig 403 拦截。

### 7.5 其余 Service 要点

| Service | 审计要点 |
|---|---|
| `UserService` | 注册二次校验+DuplicateKey 兜底 409；登录先查用户（401）→ 禁用 403 → 密码 401；`loadUserByUsername` 对禁用用户抛 UsernameNotFound，JWT 过滤器因此对旧 token 返回 401“账号不可用或登录已失效”（`JwtAuthenticationFilter:62-75`） |
| `CategoryService` | 删除前 `selectCount(equipment.categoryId)` >0 → 409；创建/更新无重名校验（D6） |
| `EquipmentService` | 管理列表含全部状态；`updateStatus` 白名单 400；`adjustStock` 行锁下计算 BOOKED/ACTIVE 时间轴峰值，低于峰值 409（`EquipmentService:118-141`） |
| `MaintenanceRecordService` | 类型白名单；费用非负；状态只允许 `PENDING→IN_PROGRESS→COMPLETED`，非法迁移 400；equipmentId 不存在 400（注意与上传的 404 不同） |
| `FileStorageService` | 5MB 限制（可 env 覆盖）；扩展名白名单 jpg/jpeg/png/gif；读前 8 字节做文件头匹配（`ImageUploadValidator`）；UUID 文件名；临时文件原子移动；删除补偿限制在上传根目录内（`FileStorageService:38-117`） |
| `FileUploadService` | 先插 `equipment_image`（sort=现有行数），再解析 `equipment.images` JSON 并把新 URL 插到数组首位，更新 equipment；解析失败抛单参 BusinessException → HTTP 500（D3/D4） |
| `OrderDetailService` | 详情只读 order/order_item 快照，不回查资源主表；`paymentStatus`/`returnStatus` 为状态派生字段；管理员版附 `user` 摘要 |

## 8. 订单状态转换表

| 当前状态 | 操作（入口） | 目标状态 | 允许条件 | 拒绝条件/响应 | 档期变化 |
|---|---|---|---|---|---|
| -(新建) | 用户 `POST /api/orders/create` | PENDING | 全部资源存在/在售或可约/容量或档期通过/时间合法 | 400 参数；404 资源缺失；409 容量或人员冲突；500 见 D1 | 每明细 +1 条 BOOKED |
| PENDING | 用户 `PUT /api/orders/cancel/{id}`（属主） | CANCELLED | 状态 PENDING | 非 PENDING 409；非属主 403 | 全部档期 → CANCELLED |
| PENDING | 管理员 `PUT /api/admin/orders/approve/{id}` | PAID | 状态 PENDING | 非 PENDING 409 | 保持 BOOKED |
| PENDING | 管理员 `PUT /api/admin/orders/reject/{id}` | CANCELLED | 状态 PENDING | 非 PENDING 409 | 全部档期 → CANCELLED |
| PAID | 定时任务（start<=now，end 未过） | RENTING | 状态 PAID | 状态竞争时条件更新失败→跳过 | BOOKED → ACTIVE |
| PAID | 定时任务（start<=now，end<now） | OVERDUE | 状态 PAID | 同上 | BOOKED → ACTIVE |
| RENTING | 定时任务（end<now） | OVERDUE | 状态 RENTING | 同上 | 保持 ACTIVE |
| RENTING | 用户 `PUT /api/orders/complete/{id}`（属主） | COMPLETED | RENTING 或 OVERDUE | 其余 409 | ACTIVE → COMPLETED |
| OVERDUE | 用户归还 | COMPLETED | 同上 | 同上 | ACTIVE → COMPLETED |
| CANCELLED/COMPLETED | 任何状态操作 | - | 无 | 409“当前状态不允许…”/“只有待审核订单…” | 无变化 |
| PAID | 用户取消 | 拒绝 | 无 | 409 专用文案（无退款流程） | 无变化 |

非法/越权补充：重复审批、重复取消、重复归还均因条件更新或前置校验返回 409；管理员调用用户侧取消/归还接口时按“订单属主”校验，管理员账号不是属主则 403。


## 9. 库存和档期逻辑

| 资源 | 模型 | 占用计算 | 冲突判定 | 释放动作 | 定时任务联动 |
|---|---|---|---|---|---|
| 器材 | 时段容量 | `SUM(quantity)` over BOOKED/ACTIVE 半开区间重叠 | `occupied + requested > capacity` → 409 | 档期 CANCELLED 或 COMPLETED 后不再计入 | 到点 BOOKED→ACTIVE（不改变占用总量，仅语义） |
| 摄影师 | 独占 | `COUNT(1)` over BOOKED/ACTIVE 重叠 | `>0` → 409 | 同上 | 同上 |
| 化妆师 | 独占 | 同摄影师，`resource_type='MAKEUP_ARTIST'` | 同上 | 同上 | 同上 |

关键细节（均有源码依据）：

1. 重叠判定统一为 `start_time < 请求end AND end_time > 请求start`（半开区间），相邻时段（前一单 end == 下一单 start）不算重叠。
2. 同一订单内多条器材明细按资源 ID 合并数量后再校验容量；人员明细重复立即 409。
3. 档期状态迁移 SQL 带 `WHERE status IN ('BOOKED','ACTIVE')`（完成/取消）或 `WHERE status='BOOKED'`（激活），失败抛 409 或跳过。
4. 库存容量调整峰值算法：把每条有效档期拆成 `(start,+q)`、`(end,-q)` 事件，按时间+增量排序后扫描取峰值；新库存低于峰值 409。该操作与下单共享 `equipment` 行锁，防止竞态。
5. `equipment.available_stock` 在创建/调整库存时与 `stock` 同步写入；订单生命周期不直接修改该列。

## 10. Flyway 迁移分析

| 项 | 结论 | 证据 |
|---|---|---|
| 默认位置 | `filesystem:${project.basedir}/src/main/resources/db/schema`，仅此目录 | `backend/pom.xml` flyway-maven-plugin |
| 版本链 | `V1__initial_schema.sql` → `V2__resource_booking.sql` → `V3__personnel_soft_delete.sql`；新空库完整执行，重复执行幂等（versioned） | `db/schema/` 实际文件 |
| 历史表 | `flyway_schema_history`；`baselineOnMigrate=false`、`cleanDisabled=true`、`outOfOrder=false`、`mixed=false`、`validateMigrationNaming=true`、`createSchemas=false` | `backend/pom.xml` |
| 非默认 SQL | `db/migration/20261208_resource_booking.sql`、`db/seed/20261208_personnel_seed.sql`、`db/demo/V100__personnel_demo_seed.sql`、`db/checks/existing_v2_preflight.sql` 均不会被 `mvn flyway:migrate` 执行；Phase 6.3 严禁手工执行 | 目录核对 |
| 应用启动 | 无 spring-boot Flyway starter，应用启动不会自动迁移；集成测试显式 `spring.flyway.enabled=false` | `pom.xml` 依赖清单、历史交接报告复核 |
| V1 内容 | 建 9 张表：`user`、`category`、`equipment`、`equipment_image`、`order`、`order_item`、`schedule`、`maintenance_record`、`sys_config` | `V1__initial_schema.sql` |
| V2 内容 | `order_item`/`schedule` 增加多态字段并回填 EQUIPMENT、放宽 legacy 字段可空；新增索引 `idx_order_item_resource`、`idx_schedule_resource_period`；建 `photographer`、`makeup_artist`（utf8mb4_0900_ai_ci） | `V2__resource_booking.sql` |
| V3 内容 | 人员表加 `deleted TINYINT NOT NULL DEFAULT 0` 与 `idx_*_deleted_status` 索引 | `V3__personnel_soft_delete.sql` |
| 默认迁移表总数 | 11 张业务表 | V1(9) + V2(2) |
| Phase 6.3 约束 | 只允许人工批准后对专用库执行默认 V1→V3；执行前后核对 `DATABASE()` 与 `flyway_schema_history` 仅含 1/2/3 | 本方案第 26/28 节 |

## 11. 数据库表结构清单

实际业务表共 11 张（Phase 6.3.0 的“11 张”结论经重新核实成立；`sys_config` 计入业务表但当前代码未消费）。

| 表名 | 用途 | 关键字段 | 主键 | 重要索引/约束 | 关联 |
|---|---|---|---|---|---|
| `user` | 账号 | username、password、role(ENUM USER/ADMIN)、status TINYINT | id AUTO | UNIQUE username | 被 order/maintenance_record.created_by 引用 |
| `category` | 器材分类 | name、icon、sort | id | 无 UNIQUE(name)（D6） | equipment.category_id FK ON DELETE SET NULL |
| `equipment` | 器材 | category_id、daily_price/deposit DECIMAL(10,2)、stock、available_stock、images JSON、status ENUM | id | KEY category_id；FK→category | 被 equipment_image/order_item/schedule/maintenance 引用 |
| `equipment_image` | 器材图片行 | equipment_id、url VARCHAR(500)、sort | id | KEY equipment_id；FK CASCADE | →equipment |
| `order` | 订单主表 | order_no UNIQUE、四个金额 DECIMAL(10,2)、status ENUM 六值、start/end_time | id | UNIQUE order_no；KEY user_id；FK→user | 被 order_item/schedule 引用 |
| `order_item` | 明细快照 | resource_type/resource_id/resource_name（V2 必填）、equipment_id/equipment_name（V2 起可空）、金额快照 | id | idx_order_item_resource；FK CASCADE→order；FK equipment_id | →order、equipment |
| `schedule` | 档期 | resource_type/resource_id/quantity（V2 必填）、equipment_id 可空、status ENUM BOOKED/ACTIVE/COMPLETED/CANCELLED | id | idx_schedule_resource_period；idx_equipment_time；FK CASCADE→order | →order、equipment |
| `maintenance_record` | 维保 | type ENUM、description TEXT NOT NULL、cost、status ENUM、created_by | id | KEY equipment_id/created_by；FK→equipment、user | →equipment、user |
| `sys_config` | 系统配置 | config_key UNIQUE、config_value | id | UNIQUE config_key | 无代码引用 |
| `photographer` | 摄影师 | name、avatar VARCHAR(500)、daily_price、deposit、status VARCHAR、deleted | id | idx_photographer_status；idx_photographer_deleted_status | 被 order_item/schedule 以 resource 引用（无 FK） |
| `makeup_artist` | 化妆师 | 同 photographer | id | idx_makeup_artist_status/deleted_status | 同上 |

## 12. Entity 与 SQL 对照

| 对照项 | 结论 |
|---|---|
| 表名映射 | 全部 `@TableName` 与 SQL 一致；`Order` 映射反引号 `` `order` `` |
| 主键 | 全部 `IdType.AUTO`，SQL 均为 BIGINT AUTO_INCREMENT |
| 字段映射 | 驼峰↔下划线开启（`map-underscore-to-camel-case: true`）；逐表核对无缺列（除 `sys_config` 无 Entity） |
| 逻辑删除 | 仅 `Photographer`/`MakeupArtist` 有 `@TableLogic deleted`，与 V3 一致；全局配置 `logic-delete-field: deleted` 对无该列的表无影响 |
| 时间字段 | `createdAt/updatedAt` 由 `MetaObjectHandlerConfig` INSERT/INSERT_UPDATE 填充；SQL 默认 CURRENT_TIMESTAMP 兜底 |
| 金额精度 | 实体 BigDecimal ↔ SQL DECIMAL(10,2)；DTO 限制整数 8 位小数 2 位 |
| 状态字段 | equipment/order/maintenance 为 SQL ENUM，实体 String；schedule ENUM 四值；personnel 为 VARCHAR+服务端白名单 |
| JSON 字段 | `equipment.images` SQL JSON ↔ 实体 String；服务端写入 `"[]"` 或 JSON 数组字符串 |
| 可空差异风险 | V2 后 `order_item.equipment_*`、`schedule.equipment_id` 可空，实体均为包装类型，一致；人员订单快照依赖 `resource_*` 字段 |
| 字符集差异 | V1 表 utf8mb4_unicode_ci；V2 人员表 utf8mb4_0900_ai_ci（本机 MySQL 9.6 可用；CI/MySQL 8.0 亦支持 0900_ai_ci；仅记录，不影响迁移） |
| 未对照表 | `sys_config` 有表无 Entity，属已知未消费（README 已声明） |

## 13. Phase 6.3.0 测试方案纠错记录

逐条对照 `PHASE_6_3_0_ENVIRONMENT_READINESS_RECHECK.md` 第 8 节与当前源码，以下假设必须纠正：

| # | 旧方案内容 | 纠正后结论 | 证据 |
|---|---|---|---|
| C-01 | fixture 同时出现 `phase63_admin_candidate` 与 `phase63_admin` | 统一为 `phase63_admin`：先注册该账号，再在专用库受控 UPDATE role='ADMIN'；全程单账号登录（第 22 节） | 6.3.0 §8.2；`UserService#register` 固定 role=USER |
| C-02 | A1 预期登录 data 含 realName | 登录响应 realName 恒为 null；断言只允许 token/userId/username/role；真实姓名用 `/api/user/info` 验证 | `UserService#login`（未调 setRealName）；D7 |
| C-03 | “PUT /api/orders/complete/{id} 最终完成订单”含糊 | 该接口是用户归还：仅 RENTING/OVERDUE→COMPLETED；管理员没有独立“完成”接口；PAID 不能直接归还 | `OrderStatusRules#canUserComplete`；`OrderService:209` |
| C-04 | 下架/维修中器材、UNAVAILABLE 人员下单预期 4xx | 当前实现返回 HTTP 500（单参 BusinessException→500）。6.3.2 应按“记录当前行为+断言 500/Result.code=500”执行，并标记缺陷 D1 待修复后回归 | `OrderService:358/387`；`GlobalExceptionHandler#resolveStatus:124` |
| C-05 | 定时任务“审批后等待进入 RENTING，最长 70 秒” | 间隔默认 60s，RENTING 最长等待约 70s 成立；但 OVERDUE 需再等一个周期（end 过期后），整体上限约 130s；且 PAID 可在首个周期直接跳 OVERDUE | `application.yml` 刷新间隔；`OrderService:150-171` |
| C-06 | F16 预期“equipmentId 不存在 404”仅指上传 | 上传关联 404 正确；但维保 create 的 equipmentId 不存在是 400。两类用例不得混用预期 | `FileUploadService#associateImage`；`MaintenanceRecordService#createRecord` |
| C-07 | 公共详情默认只见可售/可约资源 | 列表接口过滤状态，但详情接口不过滤：OFF_SALE/MAINTENANCE 器材与 UNAVAILABLE 人员可通过 ID 直接查看（缺陷 D2）。PUB 用例按当前行为断言 200 | `EquipmentController#getById` 等 |
| C-08 | 订单 remark 隐含 400 校验 | 无长度校验；>500 字符触发数据库约束→HTTP 409“数据冲突，请检查输入” | `OrderRequest`；`GlobalExceptionHandler#handleDataIntegrityViolation` |
| C-09 | 隐含分类重名会被拒 | 无唯一约束且无服务校验，重名创建成功；用例按当前行为记录（D6） | `V1` category 表；`CategoryService` |
| C-10 | 器材更新隐含“status 不变” | `PUT /api/admin/equipment/{id}` 省略 status 会重置为 ON_SALE；管理端请求必须显式携带原 status | `EquipmentService#applyBasicFields`；D9 |
| C-11 | 人员更新隐含全量覆盖 | `updateById` null 字段不清空（如想清空 description 无法通过 API 置 null）；断言不得期待置空成功 | `PhotographerService#update`；D10 |
| C-12 | 同日预约金额描述“09:00 到 18:00 为 1 天” | 正确但需精确化：天数=`ChronoUnit.DAYS.between(start,end)+1`（含头含尾）；跨日 2 天；`actualAmount=totalAmount+depositAmount`；discount 恒 0；金额精度由 DECIMAL/BigDecimal(2) 保证，无舍入策略 | `OrderService#calculateAmount:464` |
| C-13 | 隐含登录接口返回与 Mock 一致的 realName | 见 C-02；同时 `/api/user/info` JSON 含 `"password":null` 键，断言按字段存在而非缺失 | `UserController#getUserInfo`；D8 |


## 测试用例统一格式

统一用例结构说明（对全部 118 条生效）：

| 字段 | 约定 |
|---|---|
| Case ID | 各模块前缀 + 序号，唯一 |
| 优先级/风险 | P0=认证、权限、订单状态、库存、档期、金额、数据库安全；P1=主要 CRUD/筛选/分页/维保/上传；P2=边界、空态、低风险 |
| Headers | 公开接口不带 Authorization；受保护接口统一 `Authorization: Bearer <运行时获取的 token>`；上传另带 multipart Content-Type |
| Request Body | 时间格式统一 `yyyy-MM-dd HH:mm:ss`；JSON 中 `<TEST_SECRET>` 为运行时环境变量，不落盘 |
| Expected Result | 统一 `Result{code,message,data,timestamp}`；错误时 data=null；message 以第 5/6/13 节源码结论为准 |
| Database Assertion | 只读 SELECT，仅允许目标专用库（第 25 节模板） |
| Cleanup | 默认“数据保留至终审”；单独说明者除外；任何清理需人工批准 |
| 证据 | `路径#类#方法(:行号)`，根路径省略 `backend/src/main/java/com/photography/rental/` |

证据缩写：OC=`controller/OrderController`、OS=`service/OrderService`、OSR=`common/OrderStatusRules`、SS=`service/ScheduleService`、SM=`mapper/ScheduleMapper`、AC=`controller/AdminController`、ES=`service/EquipmentService`、CS=`service/CategoryService`、PS=`service/PhotographerService`、MS=`service/MakeupArtistService`、US=`service/UserService`、AR=`controller/AuthController`、UC=`controller/UserController`、MR=`service/MaintenanceRecordService`、FSt=`service/FileStorageService`、FUp=`service/FileUploadService`、FC=`controller/FileUploadController`、SC=`config/SecurityConfig(:81-91)`、GEH=`common/GlobalExceptionHandler`、JF=`common/JwtAuthenticationFilter`、EqC=`controller/EquipmentController`、PhC=`controller/PhotographerController`、MaC=`controller/MakeupArtistController`、CCat=`controller/CategoryController`、ODS=`service/OrderDetailService`、OM=`mapper/OrderMapper`、V1/V2/V3=`db/schema/V*__*.sql`。

## 14. 认证与权限测试（A1-A16，16 条）

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 HTTP/Result | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| A1 | P0 | 高 | 正常注册 | 用户名未占用 | POST `/api/auth/register` `{username:"phase63_user",password:"<TEST_SECRET>",realName:"...",phone:"",email:"..."}` | 200 code=200 | `user` +1，role=USER，status=1，password 为 BCrypt | AR#register；US#register |
| A2 | P0 | 高 | 重复用户名 | A1 已执行 | 同 A1 同 username | 409 code=409 用户名已存在 | user 行数不变 | US#register(DuplicateKey 兜底) |
| A3 | P0 | 高 | 缺必填字段 | 无 | POST register 缺 username 或 password | 400 code=400 对应 message | 无变化 | AR#login(@Valid)；GEH#handleValidationException |
| A4 | P1 | 中 | 非法长度/格式 | 无 | username 2 字符、password 5 位、phone=123、email=abc 分别请求 | 400 code=400 对应 message | 无变化 | `dto/RegisterRequest` |
| A5 | P0 | 高 | 正常登录 | A1 用户 | POST `/api/auth/login` 正确凭据 | 200；data 含 token/userId/username/role=USER；realName=null（C-02） | 无写入 | US#login |
| A6 | P0 | 高 | 错误密码 | A1 用户 | login 密码错误 | 401 code=401 用户名或密码错误 | 无写入 | US#login |
| A7 | P0 | 高 | 禁用用户登录 | `phase63_disabled` 已注册且 status=0（受控 UPDATE） | login 正确凭据 | 403 code=403 账号已被禁用 | 无写入 | US#login(status==0) |
| A8 | P0 | 高 | 无 token 访问受保护接口 | 无 | GET `/api/user/info` 无 Authorization | 401 JSON code=401 未登录或登录已过期 | 无 | JF；EP；SC:90 |
| A9 | P0 | 高 | 无效 token | 无 | GET `/api/user/info` `Bearer invalid` | 401 JSON 无效的登录凭证 | 无 | JF(catch JwtException) |
| A10 | P0 | 高 | 过期 token | 后端以短 `JWT_EXPIRATION_MS` 启动（仅 6.3.2 专用进程） | 登录后等待过期再访问 | 401 JSON 登录已过期，请重新登录 | 无 | JF(catch ExpiredJwt) |
| A11 | P0 | 高 | 普通用户访问管理端 | A1 token | GET `/api/admin/dashboard` | 403 JSON code=403 没有权限访问 | 无 | SC:87；ADH |
| A12 | P0 | 高 | 管理员访问管理端 | `phase63_admin`（role 已受控提升） | GET `/api/admin/dashboard` | 200 data 含 5 个键 | 无写入（只读 count） | AC#dashboard |
| A13 | P0 | 高 | 禁用用户旧 token 失效 | A7 用户先登录拿到 token，再置 status=0 | GET `/api/user/info` 旧 token | 401 JSON 账号不可用或登录已失效 | 无写入 | JF:62-75；US#loadUserByUsername |
| A14 | P0 | 中 | 公开接口带无效 token | 无 | GET `/api/categories/list` + `Bearer invalid` | 401 JSON（过滤器对无效凭证一律拦截，白名单不豁免坏 token） | 无 | JF（先于授权执行） |
| A15 | P0 | 高 | 普通用户访问上传 | A1 token | POST `/api/upload` multipart | 403 JSON 没有权限访问 | 无文件/库变化 | SC:88 |
| A16 | P1 | 低 | 当前用户信息 | A1 token | GET `/api/user/info` | 200；JSON 含 `"password":null`、role=USER | 无 | UC#getUserInfo |

## 15. 公共资源测试（PUB1-PUB10，10 条）

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 HTTP/Result | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| PUB1 | P1 | 低 | 分类列表 | 管理员已建 phase63 分类 | GET `/api/categories/list`（无 token） | 200；按 sort,id 排序 | 只读 | CCat#list；SC:82 |
| PUB2 | P1 | 低 | 器材列表无过滤 | ON_SALE 器材已建 | GET `/api/equipment/list` | 200；仅 ON_SALE | 只读 | EqC#list；ES#listByCategory |
| PUB3 | P1 | 低 | 器材关键字搜索 | 同上 | GET `/api/equipment/list?keyword=phase63` | 200；like name 匹配且仅 ON_SALE | 只读 | ES#searchByName |
| PUB4 | P1 | 低 | 器材分类过滤 | 两个分类各 1 件 ON_SALE | `?categoryId=<id>` | 200；仅该分类 | 只读 | ES#listByCategory |
| PUB5 | P1 | 低 | 在售器材详情 | ON_SALE 器材 | GET `/api/equipment/{id}` | 200；字段与库一致 | 只读 | EqC#getById |
| PUB6 | P2 | 中 | 非在售器材详情可见（D2 当前行为） | OFF_SALE 器材 | 同上 | 200（记录缺陷行为，不做 404 断言） | 只读 | EqC#getById（无 status 过滤） |
| PUB7 | P1 | 低 | 不存在器材 404 | 无 | GET `/api/equipment/999999` | 404 code=404 器材不存在 | 无 | EqC#getById |
| PUB8 | P1 | 低 | 摄影师列表仅 AVAILABLE | AVAILABLE+UNAVAILABLE 各 1 | GET `/api/photographers/list` | 200；仅 AVAILABLE | 只读 | PhC#list；PS#listAvailable |
| PUB9 | P1 | 低 | 化妆师列表仅 AVAILABLE | 同上（独立数据） | GET `/api/makeup-artists/list` | 200；仅 AVAILABLE | 只读 | MaC#list；MS#listAvailable |
| PUB10 | P2 | 低 | 不存在人员 404 + UNAVAILABLE 详情可见 | UNAVAILABLE 摄影师 | `GET /api/photographers/999999`→404；`GET /api/photographers/{unavailableId}`→200（D2） | 同左 | 只读 | PhC#getById |

## 16. 器材租赁测试（EQ1-EQ18，18 条）

统一前置：管理员创建 `phase63_eq_*` 器材（容量/价格见各行），`phase63_user`/`phase63_user_b` 两个普通账号，远期时段默认 `2030-03-01 09:00:00 → 2030-03-01 18:00:00`。金额按 C-12 口径计算。

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 HTTP/Result | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| EQ1 | P0 | 高 | 正常下单 | 器材 100/天、押金 50、容量 3 | POST `/api/orders/create` items=[{resourceType:EQUIPMENT,resourceId,quantity:2}] 远期时段 | 200；PENDING；total=200、deposit=100、actual=300 | order/order_item/schedule 各 +1；schedule BOOKED quantity=2；available_stock 不变 | OS#createOrder:52；SM#sumEquipmentOccupiedQuantity |
| EQ2 | P0 | 高 | 器材不存在 | 无 | items resourceId=999999 | 404 器材不存在 | 三表无新行 | OS#lockResources:315 |
| EQ3 | P0 | 高 | 下架器材下单（D1 当前行为） | OFF_SALE 器材 | 正常 items | 500 code=500 “…已下架或维修中”（记录缺陷，非期望态） | 三表无新行 | OS#validateEquipmentCapacities:358；GEH#resolveStatus |
| EQ4 | P1 | 中 | quantity=0 | ON_SALE 器材 | quantity:0 | 400 租赁数量至少为1 | 无新行 | `dto/OrderRequest` @Min(1)；OS#resolveQuantity |
| EQ5 | P1 | 中 | quantity=-1 | 同上 | quantity:-1 | 400 | 无新行 | 同上 |
| EQ6 | P0 | 高 | 超容量 | 容量 3，已占 2 | quantity:2 | 409 “…剩余 1，本次需要 2” | 无新行 | OS:351-370 |
| EQ7 | P0 | 高 | 同用户重叠但在容量内 | 容量 3，EQ1 已占 2 | 同用户同时段 quantity:1 | 200 新订单 | 占用合计=3 | SM 半开区间 SQL |
| EQ8 | P0 | 高 | 不同用户重叠 | 容量 1，用户 A 已订 | 用户 B 同时段 quantity:1 | 409 容量不足 | 无新行 | 同上 |
| EQ9 | P0 | 高 | 部分库存可订 | 容量 3，已占 1 | quantity:2 | 200 | 占用=3；schedule 两行 quantity 合计 | OS 容量公式 |
| EQ10 | P0 | 高 | 取消释放档期 | EQ6 中用户 A 的 PENDING 单 | PUT `/api/orders/cancel/{id}`（属主） | 200 | order CANCELLED；关联 schedule 全 CANCELLED | OS#cancelOrder:188；SS#cancelSchedule |
| EQ11 | P0 | 高 | 取消后重新下单 | EQ10 释放后 | 同 EQ6 参数 | 200 | 新 BOOKED；旧 CANCELLED 不计占用 | SM 统计只含 BOOKED/ACTIVE |
| EQ12 | P0 | 高 | 管理员审批 | EQ1 订单 | PUT `/api/admin/orders/approve/{id}` | 200 | order PAID；schedule 仍 BOOKED | OS#approveOrder:227 |
| EQ13 | P0 | 高 | 用户归还 | 动态订单 start=now+2s、end=now+2h，已 PAID；等待定时任务 RENTING（≤70s） | PUT `/api/orders/complete/{id}` | 200 | order COMPLETED；schedule ACTIVE→COMPLETED | OS#completeOrder:209；SS#completeSchedule |
| EQ14 | P0 | 高 | 逾期流转 | start=now+2s、end=now+5s 订单 PAID | 等待定时任务（≤130s）不请求 | order RENTING→OVERDUE；schedule ACTIVE | OS#refreshRentalStatuses:150；OM 查询 SQL |
| EQ15 | P2 | 中 | PAID 直接逾期 | start=now+2s、end=now+3s，审批后立即过 end | 等待首拍 | order 直接 PAID→OVERDUE（跳过 RENTING） | schedule BOOKED→ACTIVE | OS:158-164 |
| EQ16 | P0 | 高 | 非法状态操作 | CANCELLED、PAID、COMPLETED 订单各 1 | 分别调用 cancel/complete/approve 组合 | 全部 409（PAID 取消为专用文案） | 状态不变 | OSR 全方法；OS 条件更新 |
| EQ17 | P0 | 高 | 并发容量竞争 | 容量 1 的器材 | 两个用户并发 create（专线程工具，非串行） | 恰一 200，另一 409 | 仅一条 BOOKED；无超卖 | ES 行锁；OS#lockResources 注释 |
| EQ18 | P0 | 高 | 含头含尾计价 | 100/天、50 押金 | 同日 09-18 与跨日 03-01 09:00→03-02 18:00 | 同日 total=100；跨日 total=200；actual=total+deposit | order_item.subtotal 一致 | OS#calculateAmount:464 |

## 17. 摄影师预约测试（PH1-PH12，12 条）

统一前置：`phase63_ph_*` 摄影师（500/天、押金 100），时段同第 16 节；人员金额=price×days（quantity 恒 1）。

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| PH1 | P0 | 高 | 正常预约 | AVAILABLE 摄影师 | create items=[{PHOTOGRAPHER,resourceId,quantity:1}] | 200；total=500、deposit=100、actual=600 | schedule BOOKED resource_type=PHOTOGRAPHER quantity=1 | OS:97-99；SS#createSchedule |
| PH2 | P0 | 高 | 跨用户重叠冲突 | PH1 已订 | 用户 B 同摄影师同时段 | 409 该时段已有预约 | 无新行 | OS#validatePersonnelAvailability；SM#countPersonnelConflicts |
| PH3 | P0 | 高 | 同用户重叠 | PH1 订单未取消 | 用户 A 再订同摄影师相邻但不重叠时段（end==start） | 200（半开区间相邻不冲突） | 第二条 BOOKED；两行时间首尾相接 | SM SQL 条件 |
| PH4 | P0 | 高 | 不可约人员下单（D1） | UNAVAILABLE 摄影师 | 正常 items | 500 code=500 “…当前不可预约”（记录缺陷） | 无新行 | OS:387 |
| PH5 | P1 | 中 | quantity≠1 拒绝 | AVAILABLE | quantity:2 | 400 摄影师/化妆师数量固定为1 | 无新行 | OS#resolveQuantity |
| PH6 | P1 | 中 | 同单重复同一人员 | AVAILABLE | items 含两条同摄影师 | 409 同一订单不能重复预约同一人员 | 无新行 | OS#normalizeItems:290 |
| PH7 | P0 | 高 | 取消预约 | PH1 PENDING | 属主 cancel | 200 | order+schedule 均 CANCELLED | OS:188；SS#cancelSchedule |
| PH8 | P0 | 高 | 审批 | 新 PENDING 预约 | admin approve | 200 | order PAID；schedule BOOKED | OS:227 |
| PH9 | P0 | 高 | 拒绝释放档期 | 另一 PENDING | admin reject | 200 | order CANCELLED；schedule CANCELLED | OS:238 |
| PH10 | P0 | 高 | 活动预约阻止删除 | 有 BOOKED 档期摄影师 | DELETE `/api/admin/photographers/{id}` | 409 该摄影师存在未完成预约 | 行未删除（deleted=0） | PS#delete |
| PH11 | P1 | 中 | 无档期删除为逻辑删除 | 无档期测试行 | 同上 | 200 | deleted=1，行仍在 | PS#delete；V3 |
| PH12 | P0 | 高 | 非法时间 | AVAILABLE | start>=end 或 start<=now | 400 对应 message | 无新行 | OS:56-59；SS#validateTimeRange |

## 18. 化妆师预约测试（MA1-MA12，12 条）

统一前置：`phase63_ma_*` 化妆师（500/天、押金 100）。数据与摄影师完全隔离。

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| MA1 | P0 | 高 | 正常预约 | AVAILABLE | items MAKEUP_ARTIST quantity=1 | 200；金额同 PH1 口径 | schedule resource_type=MAKEUP_ARTIST | OS:97；MS#create |
| MA2 | P0 | 高 | 跨用户重叠 | MA1 已订 | 用户 B 同化妆师同时段 | 409 | 无新行 | SM#countPersonnelConflicts |
| MA3 | P0 | 高 | 不可约（D1） | UNAVAILABLE | 正常 | 500 当前不可预约 | 无新行 | OS:387 |
| MA4 | P1 | 中 | quantity≠1 | AVAILABLE | quantity:2 | 400 固定为1 | 无新行 | OS#resolveQuantity |
| MA5 | P1 | 中 | 同单重复 | AVAILABLE | 两条同化妆师 | 409 | 无新行 | OS#normalizeItems |
| MA6 | P0 | 高 | 取消 | PENDING | cancel | 200 | 双 CANCELLED | OS:188 |
| MA7 | P0 | 高 | 审批 | PENDING | approve | 200 | PAID/BOOKED | OS:227 |
| MA8 | P0 | 高 | 拒绝 | PENDING | reject | 200 | CANCELLED/CANCELLED | OS:238 |
| MA9 | P0 | 高 | 活动预约阻止删除 | 有 BOOKED | DELETE makeup-artists/{id} | 409 该化妆师存在未完成预约 | 未删除 | MS#delete |
| MA10 | P1 | 中 | 无档期删除 | 无档期 | 同上 | 200 | deleted=1 | MS#delete |
| MA11 | P0 | 高 | 非法时间 | AVAILABLE | 同 PH12 | 400 | 无新行 | OS:56 |
| MA12 | P2 | 低 | 与摄影师实现一致性抽查 | 同期数据 | 对比 MA1-MA11 响应结构/状态迁移 | 与 PH 模块一致（第 7.3 节） | 只读 | MS 全文；PS 全文 |

## 19. 用户订单测试（UO1-UO10，10 条）

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| UO1 | P1 | 低 | 我的订单列表 | 用户 A 多状态订单 | GET `/api/orders/my` | 200；仅当前用户 | 只读 | OC#myOrders；OS#getUserOrders |
| UO2 | P1 | 低 | 分页边界 | ≥3 条订单 | `page=1&size=2`、`page=0`、`size=500` | 200；page 归 1、size 截 100 | 只读 | OS:246-248 |
| UO3 | P1 | 低 | 状态筛选 | 混合状态 | `status=PENDING`、空串、非法值 | 200/200 空列表/200 空列表（非法值按 eq 无匹配，不报错） | 只读 | OS#getUserOrders eq 条件 |
| UO4 | P0 | 高 | 本人详情 | 用户 A 订单 | GET `/api/orders/{id}` | 200；无 user 摘要；含 paymentStatus/returnStatus/rentalDays/items | 只读 | ODS#getUserOrderDetail |
| UO5 | P0 | 高 | 访问他人订单 | 用户 B token + A 的订单 | 同上 | 403 无权查看该订单 | 无 | ODS:35-37 |
| UO6 | P0 | 高 | 快照不被主数据覆盖 | UO4 后管理员改器材名/价格 | 重新 GET 详情 | 快照保持旧名/旧价 | 只读 | ODS#buildDetail 注释 |
| UO7 | P0 | 高 | 取消 | PENDING | cancel | 200 | 双 CANCELLED | OS:188 |
| UO8 | P0 | 高 | 归还 | RENTING（复用 EQ13 数据流） | complete | 200 | COMPLETED/COMPLETED | OS:209 |
| UO9 | P0 | 高 | 非法状态 | PAID/CANCELLED/COMPLETED | cancel/complete | 409 对应文案 | 无变化 | OSR；OS |
| UO10 | P0 | 高 | 订单-档期一致性 | 复用 UO7/UO8 | 只读核对 | order 状态与全部关联 schedule 状态满足第 8 节映射 | SELECT 对照 | SS/SM SQL |

## 20. 管理端测试（ADM1-ADM30，30 条）

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| ADM1 | P1 | 中 | 新增器材 | 分类已建 | POST `/api/admin/equipment` 合法 body | 200；stock=availableStock；images="[]" | equipment +1 | ES#createEquipment |
| ADM2 | P1 | 中 | 更新不改库存、status 缺省重置 | ADM1 器材 | PUT `/api/admin/equipment/{id}` 不带 status；再带原 status | 第一次后 status=ON_SALE（记录 D9）；第二次恢复 | 基础字段更新，stock 两列不变 | ES#updateEquipment |
| ADM3 | P0 | 高 | 库存调整成功 | 记录占用峰值 peak | PUT `/{id}/stock` stock>=peak | 200 | stock=available_stock=新值 | ES#adjustStock:118 |
| ADM4 | P0 | 高 | 低于峰值拒绝 | stock=peak-1 | 同上 | 409 不能低于当前有效预约占用峰值 | 不变 | ES:126-131 |
| ADM5 | P1 | 低 | 状态流转 | ON_SALE 器材 | PUT `/status/{id}?status=OFF_SALE` 再 `ON_SALE` | 两次 200 | status 变化 | ES#updateStatus:60 |
| ADM6 | P1 | 低 | 非法状态值 | 同上 | `status=FOO` | 400 器材状态不合法 | 不变 | ES:61-63 |
| ADM7 | P1 | 低 | 新增分类 | 无 | POST `/api/admin/categories` | 200 | category +1 | CS#createCategory |
| ADM8 | P1 | 低 | 更新分类 | ADM7 | PUT `/{id}` | 200 | 字段更新 | CS#updateCategory |
| ADM9 | P1 | 低 | 删除未引用分类 | 新建专测分类 | DELETE | 200 | 行删除 | CS#deleteCategory |
| ADM10 | P0 | 高 | 被引用分类删除保护 | 分类被器材引用 | DELETE | 409 该分类仍被器材引用 | 器材与分类保留 | CS:37-43 |
| ADM11 | P2 | 低 | 重名分类（D6 当前行为） | 已有同名 | POST 同名 | 200 创建成功（记录缺口） | category +1 | CS；V1 无 UNIQUE |
| ADM12 | P1 | 中 | 新增摄影师 | 无 | POST photographers 合法实体 | 200；缺省 AVAILABLE | photographer +1 | PS#create |
| ADM13 | P1 | 中 | 更新摄影师 | ADM12 | PUT；body 带 name/price 等 | 200；null 字段不清空（D10） | 目标字段更新 | PS#update |
| ADM14 | P1 | 低 | 状态调整 | AVAILABLE | PUT body status=UNAVAILABLE | 200 | status=UNAVAILABLE | PS#normalizeAndValidate |
| ADM15 | P1 | 低 | 删除无档期摄影师 | 新建行 | DELETE | 200 | deleted=1 | PS#delete |
| ADM16 | P0 | 高 | 有档期删除拒绝 | PH1 数据 | DELETE | 409 存在未完成预约 | deleted=0 | PS#delete |
| ADM17 | P1 | 中 | 新增化妆师 | 无 | POST makeup-artists | 200 | makeup_artist +1 | MS#create |
| ADM18 | P1 | 中 | 更新化妆师 | ADM17 | PUT | 200 | 更新成功；null 不清空 | MS#update |
| ADM19 | P1 | 低 | 状态调整 | AVAILABLE | PUT UNAVAILABLE | 200 | 状态更新 | MS |
| ADM20 | P1 | 低 | 删除无档期化妆师 | 新建行 | DELETE | 200 | deleted=1 | MS#delete |
| ADM21 | P0 | 高 | 有档期删除拒绝 | MA1 数据 | DELETE | 409 | deleted=0 | MS#delete |
| ADM22 | P1 | 低 | 订单列表筛选分页 | 混合订单 | GET `/api/admin/orders/list` page/size/status | 200 | 只读 | AC#orderList；OS#getAdminPage |
| ADM23 | P0 | 高 | 管理员订单详情 | 用户订单 | GET `/api/admin/orders/{id}` | 200；含 user 摘要（无 password）与快照 | 只读 | AC#orderDetail；ODS#getAdminOrderDetail |
| ADM24 | P0 | 高 | 重复/非法审批 | PAID 订单 | approve | 409 只有待审核订单可以审批 | 不变 | OS:229-231 |
| ADM25 | P0 | 高 | 非法拒绝 | COMPLETED 订单 | reject | 409 | 不变 | OS:240-242 |
| ADM26 | P1 | 中 | 创建维保 | 器材存在 | POST `/api/admin/maintenance/create` `{equipmentId,type:"REPAIR",description:"phase63",cost:10}` | 200；status=PENDING；created_by=管理员 id | maintenance_record +1 | MR#createRecord |
| ADM27 | P1 | 低 | 状态流转 | PENDING 记录 | PUT status/{id}?status=IN_PROGRESS 再 COMPLETED | 两次 200 | status 变化 | MR ALLOWED_TRANSITIONS |
| ADM28 | P1 | 低 | 非法迁移/非法类型 | PENDING/COMPLETED | PENDING→COMPLETED、COMPLETED→IN_PROGRESS、type=FOO | 400 | 不变 | MR:47-60 |
| ADM29 | P1 | 低 | Dashboard/Charts 只读且结构正确 | 业务数据存在 | GET dashboard、charts | 200；charts 四键齐 | 无写入（只读） | AC#dashboard/#charts |
| ADM30 | P2 | 低 | 用户列表（预留接口） | A1 用户 | GET `/api/admin/users/list?keyword=phase63` | 200；password=null | 只读 | AC#userList |

维保补充断言：`equipmentId` 不存在返回 400“器材不存在”（非 404，见 C-06）；负 cost 返回 400；description 缺省为 NULL 时触发 HTTP 409 数据冲突（D5）。

## 21. 文件上传测试（UP1-UP10，10 条）

| ID | 优 | 险 | 目标 | 前置 | 请求 | 预期 | DB 断言 | 证据 |
|---|---|---|---|---|---|---|---|---|
| UP1 | P1 | 中 | 正常 PNG 上传 | ADMIN token；ADM1 器材；专用上传目录 | POST `/api/upload` multipart（真实 1x1 PNG）+equipmentId | 200 data=/uploads/<uuid>.png | equipment_image +1；equipment.images 数组首位为新 URL | FC#upload；FUp#associateImage |
| UP2 | P0 | 高 | 普通用户 403 | USER token | 同上 | 403 没有权限访问 | 无文件/库变化 | SC:88；ADH |
| UP3 | P1 | 中 | 超大文件 | >5MB（默认配置）图片 | 同上 | 400 上传文件大小超过限制 | 无 | FSt#store:41-45；GEH#handleMaxUploadSize |
| UP4 | P1 | 中 | 非法扩展名 | `.txt` 内容任意 | 同上 | 400 只支持 jpg/png/gif 格式的图片 | 无 | FSt#safeExtension:101 |
| UP5 | P1 | 中 | 文件头不匹配 | `.png` 扩展名 + 文本内容 | 同上 | 400 文件内容与图片格式不匹配 | 无 | FSt#validateImageContent；ImageUploadValidator |
| UP6 | P1 | 中 | 器材不存在 | ADMIN token | equipmentId=999999 + 真实 PNG | 404 器材不存在；文件被补偿删除 | 无行；专用目录无孤儿文件 | FUp:32-33；FSt#deleteQuietly |
| UP7 | P0 | 高 | 关联失败补偿删除 | 预置该器材 images 为非法 JSON（受控 SQL）后上传 | 同 UP1 | 500（D3 链路）或 404；无论哪种，本次文件均已删除 | equipment_image 无新行；目录无新文件 | FC:32-38；FSt#deleteQuietly |
| UP8 | P1 | 低 | images 追加顺序 | 已有 1 张图 | 再传一张 | 200；新图插到数组首位 | equipment.images JSON 首位=新 URL；equipment_image sort 递增 | FUp:45-56 |
| UP9 | P1 | 低 | 无 token 上传 | 无 | 同上 | 401 | 无 | SC:88；JF/EP |
| UP10 | P2 | 中 | 损坏 images 后上传行为（D3 证据固化） | 受控写入 `images="not-json"` | 上传真实 PNG | 500 器材图片数据格式错误 | equipment_image 已插入？——否：事务回滚，无新行；文件补偿删除 | FUp:41-45 单参 BusinessException；FC 补偿 |

上传专项说明：UP7/UP10 依赖受控 UPDATE 制造脏数据，仅允许在专用库执行并在用例内记录 SQL 时间与目的；失败后该器材的 images 需人工恢复，不作自动清理。

## 22. 测试数据 Fixture 设计

| Fixture | 创建方式 | 关键约束 |
|---|---|---|
| `phase63_user` | `POST /api/auth/register`，密码=`<TEST_SECRET>`（运行时环境变量） | role=USER、status=1；禁止复用业务库账号 |
| `phase63_user_b` | 同上 | 用于跨用户冲突/越权用例 |
| `phase63_admin` | 注册后，在专用库受控执行 `UPDATE user SET role='ADMIN' WHERE username='phase63_admin'` | 唯一管理员标识（C-01）；提升动作记录时间/目标库/目的；禁止 `phase63_admin_candidate` 命名 |
| `phase63_disabled` | 注册后受控 `UPDATE user SET status=0` | 用于 A7/A13 |
| `phase63_cat_*` | 管理员 API 创建 | 名称带前缀；删除用例使用独立行 |
| `phase63_eq_*` | 管理员 API 创建 | 每用例组独立容量/价格（见 EQ 各行） |
| `phase63_ph_*` / `phase63_ma_*` | 管理员 API 创建 | 两类资源 ID 空间独立，禁止互借 |
| 订单/档期 | 全部通过 `POST /api/orders/create` 产生 | 禁止直接 INSERT 订单；禁止固定历史 ID |
| 时间槽 | 远期 `2030-03-01 09:00:00→18:00:00`；近未来动态 `now+2s→now+2h`（归还）、`now+2s→now+5s`（逾期） | 近未来用例必须容忍定时任务最长约 130s |
| 运行时状态传递 | 测试进程内 Map 保存 `username→token`、`资源名→id`、`订单名→orderId` | 禁止固定数据库 ID；禁止依赖历史数据 |
| 图片文件 | 测试内动态生成最小 PNG/JPEG 字节 | 禁止读取 `uploads/` 既有文件；上传目录独立（第 26 节） |

密码/secret 约束：`PHASE63_TEST_USER_PASSWORD`、`PHASE63_TEST_ADMIN_PASSWORD` 等只从环境变量读取；任何报告、截图、trace、日志不得出现明文。

## 23. Playwright 独立测试资产设计（只设计，不创建）

目标资产（Phase 6.3.2 经人工批准后新增）：

1. `frontend/e2e/phase63-real-api.spec.js`：唯一真实 API spec；严禁引入 `page.route('**/api/**')` 或任何 `installApiMocks`；不得 import phase5 文件。
2. `frontend/playwright.phase63.config.js`：独立配置，建议 `testDir: './e2e'` + `testMatch: /phase63-real-api\.spec\.js/`，避免命中 phase5；`workers: 1`、`fullyParallel: false`（订单状态/容量用例有顺序依赖）；`reuseExistingServer: false`（快速失败，不复用未知服务）。
3. 独立启动脚本建议暂缓：现有 `npm run dev` 走 `vite.config.js`，其 `/api` 代理硬编码 `http://localhost:8080`（`frontend/vite.config.js`）。真实联调需要后端固定端口一致（建议直接使用隔离后端端口 18080 并通过环境变量方式在 6.3.2 决定：要么后端就用 18080 并临时以 CLI 覆盖代理目标，要么后端用 8080 空闲实例；无论哪种，禁止复用现有 8080 进程）。
4. 环境变量入口：`PLAYWRIGHT_BASE_URL`（前端地址）、`API_BASE_URL`（后端地址）、`DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET/UPLOAD_DIR` 仅注入被测后端进程；Playwright 进程只读取 `PLAYWRIGHT_BASE_URL/API_BASE_URL` 与测试账号密码变量。
5. 认证方式：用例通过真实 `POST /api/auth/login` 换取 token；不得向 localStorage 手工伪造管理员身份来替代真实登录。
6. 失败产物：`trace: 'retain-on-failure'`、`screenshot: 'only-on-failure'`、`video: 'off'`，输出目录与 phase5 的 `test-results` 隔离（如 `test-results-phase63`）。

模块拆分与依赖（同 spec 内顺序执行）：

| 顺序 | 模块 | 依赖 |
|---|---|---|
| 1 | auth（A1-A16） | 仅数据库初始迁移完成 |
| 2 | admin 基础资源（ADM1/7/12/17 等创建类） | admin 账号就绪 |
| 3 | public resources（PUB） | 第 2 步资源 |
| 4 | equipment rental（EQ） | 第 2 步器材与分类 |
| 5 | photographer / makeup（PH/MA） | 各自资源；与第 4 步无共享数据 |
| 6 | user orders（UO） | 第 4/5 步产生的订单 |
| 7 | admin management（ADM 其余） | 前序数据 |
| 8 | upload（UP） | ADM1 器材；置于 CRUD 后避免文件计数干扰 |
| 9 | regression（EQ18/MA12/ADM29 抽查） | 全部前序数据 |

## 24. 测试执行顺序

1. 人工完成第 28 节全部前置确认；专用库已迁移 V1→V3 且 `flyway_schema_history` 仅 1/2/3。
2. 启动隔离后端（独立端口+专用库+专用上传目录），执行只读预检（第 25 节 P-1/P-2）。
3. 启动隔离前端 dev server（独立端口）。
4. 运行 `auth` → 资源创建 → `public` → `equipment` → `photographer` → `makeup` → `user orders` → `admin` → `upload` → `regression`。
5. 近未来状态类用例（EQ13/14/15、UO8/UO10）每条之间允许定时任务等待；单条用例超时需≥150s。
6. 全程只读 DB 断言；不逐用例清库；阶段结束保留全部数据待终审。
7. 结束后停止隔离进程（人工执行），再次只读核对 `DATABASE()`、表计数与上传目录清单，写入执行报告。

## 25. 数据库只读断言设计

Phase 6.3.1 未连接数据库，以下模板仅供 6.3.2 在专用库执行（全部为 SELECT）：

```sql
-- P-1 目标确认
SELECT DATABASE();
-- P-2 迁移确认
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
-- P-3 业务表清单（应为 11 张）
SELECT table_name FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history';
-- P-4 订单-档期一致性
SELECT o.id, o.status, s.status AS schedule_status, s.resource_type, s.quantity
FROM `order` o JOIN schedule s ON s.order_id = o.id
WHERE o.order_no LIKE 'PHR%';
-- P-5 容量占用
SELECT resource_id, SUM(quantity) FROM schedule
WHERE resource_type='EQUIPMENT' AND status IN ('BOOKED','ACTIVE')
GROUP BY resource_id;
-- P-6 逻辑删除
SELECT id, name, deleted FROM photographer WHERE name LIKE 'phase63%';
```

断言规则：只允许 SELECT/information_schema；写入只能来自业务 API 与第 22 节声明的受控 fixture UPDATE（admin 提权、禁用账号、D3 脏数据），每条受控 SQL 必须记录时间与目的；禁止 TRUNCATE/DROP/DELETE/UPDATE 业务数据作为清理。

## 26. 环境隔离方案

| 维度 | Phase 6.3 方案 |
|---|---|
| 数据库 | 专用库 `photography_rental_phase6_test_20261210_01`（人工确认未占用并批准创建后使用）；禁止复用 `photography_rental`、Phase 2-5 测试库、CI schema |
| 连接覆盖 | 后端进程显式 `DB_URL/DB_USERNAME/DB_PASSWORD`；不依赖 application-dev 默认值；不继承现有 8080 进程环境 |
| 迁移 | 人工批准后 `mvn -B flyway:migrate` 指向专用库；`flyway:info` 前后留痕；禁止 demo/seed/历史 migration |
| 后端 | 项目声明 Java 17；新进程显式 `JWT_SECRET`（独立随机值）与 `UPLOAD_DIR`（专用空目录）；建议端口 18080，避免与既有 8080 冲突 |
| 前端 | 独立端口（如 15173）；`vite.config.js` 代理硬编码 8080 的问题按第 23 节方案处理，保证 `/api` 只指向隔离后端 |
| Playwright | 独立配置、独立输出目录、`reuseExistingServer:false`、无 mock |
| 进程现状 | 6.3.0 记录 8080（PID 7840，Java）、5173（PID 3224，Vite）、3306 多连接；本轮未重新探测，处置权在人工（第 28 节） |
| MySQL 权限 | 若无法保证测试账号仅能访问专用 schema（MySQL 权限按账号+库授权，通常可为单库授权），必须人工确认账号授权范围；未确认前不得开始写入 |

## 27. 测试风险与未确认事项

缺陷与行为记录（不得在本阶段修复）：

| 编号 | 严重度 | 问题 | 位置 | 影响/建议 |
|---|---|---|---|---|
| D1 | 高（契约缺陷） | 非在售器材、UNAVAILABLE 人员下单返回 HTTP 500 | `OrderService:358`、`OrderService:387`（单参 BusinessException 默认 code=500） | 语义错误；建议改 400/409；6.3.2 先按 500 断言记录现状 |
| D2 | 中 | 公共详情不过滤状态 | `EquipmentController#getById`、`PhotographerController#getById`、`MakeupArtistController#getById` | 下架/不可约资源可被直达详情；建议详情同样过滤或 404 |
| D3 | 中 | 管理端可写入任意 images 字符串；损坏 JSON 使后续上传恒 500 | `AdminController#updateEquipmentImages`；`FileUploadService:41-45` | 建议校验 JSON 数组；修复前上传用例按 UP7/UP10 记录 |
| D4 | 中 | 并发上传同一器材时 images JSON 读改写非原子，可能丢失并发 URL（equipment_image 行仍在） | `FileUploadService#associateImage` | 建议器材行锁或 DB 端追加；测试仅标注风险，不制造并发上传 |
| D5 | 低 | remark/maintenance description/人员字段长度与空值依赖 DB 约束，返回 409“数据冲突”而非 400 | `OrderRequest`；`MaintenanceRecordService`；人员服务 | 建议 DTO 补校验；用例按当前契约断言 |
| D6 | 低 | 分类名可重复 | `V1` category 无 UNIQUE；`CategoryService` 无重名校验 | 记录产品缺口 |
| D7 | 低 | 登录响应 realName 恒 null | `UserService#login` | 断言按第 14 节 |
| D8 | 低 | `/api/user/info` 含 `"password":null` 键 | `UserController#getUserInfo` | 信息面注意项，非泄露 |
| D9 | 低 | 器材更新缺省 status 重置 ON_SALE | `EquipmentService#applyBasicFields` | 管理端请求必须显式带 status |
| D10 | 低 | 人员更新 null 字段不清空 | `PhotographerService#update`、`MakeupArtistService#update` | 断言不得期待置空 |

未确认事项（本轮边界内无法验证，6.3.2 必须确认）：

1. 专用库是否存在/名称未占用；MySQL 测试账号 schema 级授权范围。
2. 8080/5173 现有进程与 3306 连接的实时归属（本轮未探测端口/进程）。
3. dev 默认数据库凭据当前是否可用（历史报告结论相互矛盾；连接行为本身被本阶段禁止）。
4. 定时任务对近未来订单的实际切换耗时与 OVERDUE 直达行为（EQ14/EQ15）。
5. JWT 短过期下的 401 文案与缓存行为（A10 需专用启动参数）。
6. 并发容量竞争（EQ17）需专用线程/工具，串行 API 调用不能替代。
7. Playwright 与 Vite 代理端口方案（第 23 节第 3 点）最终选型。

## 28. Phase 6.3.2 前置条件

进入真实联调前必须逐项人工确认并留痕：

1. 处置既有 8080/5173 进程与 3306 连接（保留或停止，明确责任）。
2. 批准创建专用库 `photography_rental_phase6_test_20261210_01` 并确认名称未占用。
3. 提供独立测试账号与最小权限；明确其 DDL 能力；Flyway 凭据与应用凭据分离或经批准共用。
4. 提供 `JWT_SECRET`、`UPLOAD_DIR`、测试账号密码的运行时注入方式；确认不会写入仓库/报告。
5. 批准对专用库执行 V1→V3 迁移及第 22 节的三类受控 fixture UPDATE。
6. 批准新增 `frontend/e2e/phase63-real-api.spec.js` 与 `frontend/playwright.phase63.config.js`（本阶段未创建）。
7. 批准独立后端端口与前端端口方案（含 Vite 代理目标处理）。
8. 确认清理策略：默认保留全部数据，终审后另行批准备份与清理。

## 29. 最终结论

Phase 6.3.1 的文档化目标已完成：核心 API、DTO、权限、状态机、库存/档期、迁移结构与隔离要求均已按当前源码核实并固化为 118 条可执行用例；Phase 6.3.0 方案中的 13 项假设已逐条纠错；10 项缺陷/行为记录与 7 类未确认事项已显式列出。

结论：**满足进入 Phase 6.3.2 的文档化条件，但不满足直接开始真实联调的条件。** 必须先完成第 28 节全部人工确认项。本阶段到此停止，不启动服务、不连接数据库、不执行真实联调，等待人工验收。


