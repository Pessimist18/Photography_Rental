# Phase 6.3.2-A：真实 API 联调执行前置检查报告

## 1. 执行时间与结论

- 执行时间：2026-12-10 15:13:13 +08:00。
- 执行状态：已完成 Phase 6.3.2-A 的只读前置检查与人工授权清单整理。
- 唯一新增文件：`PHASE_6_3_2_A_PREFLIGHT_REPORT.md`。
- 最终结论：尚未具备进入 Phase 6.3.2-B 的完整条件。隔离环境所需端口当前空闲，但数据库、专用库、账号、迁移、fixture UPDATE、Playwright 新增文件、代理修改和数据保留等事项均仍需人工确认。

## 2. 执行范围与只读边界

本次仅执行静态检查和只读系统检查：

1. 只读读取源码、配置、Markdown、Git 元数据、文件存在性和文件元数据。
2. 只读查询 Windows TCP 监听和连接状态、PID、可见进程名与进程路径。
3. 未启动、停止或重启任何进程。
4. 未连接数据库，未执行 SQL、Flyway、迁移、事务或查询。
5. 未调用任何真实 API。
6. 未运行 Playwright、单元测试、集成测试或其他测试。
7. 未修改、创建、删除、移动或覆盖既有项目文件。
8. 未执行任何 Git 写操作。
9. 未修改环境变量、凭据、配置或系统设置。
10. 未自动修复任何发现的问题。
11. 配置中敏感值只做机制级遮蔽检查，未写入本报告；`photography_rental_phase6_test_20261210_01` 是否已被占用未验证。

## 3. Phase 6.3.1 报告一致性复核

### 3.1 结论

`PHASE_6_3_1_REAL_API_TEST_PLAN.md` 存在一处明确的统计口径错误：执行摘要和第 5 节末尾均称有 13 个 Controller，但第 5 节末尾实际枚举的 Controller 名称只有 12 个。后端源码也确认只有 12 个 Controller Java 文件和 12 个 Controller 类。未发现第 13 个业务 Controller。

44 个端点数量本身与源码一致。报告路由表中化妆师管理端 4 个端点被合并为 1 行，因此按 Markdown 表格逐行解析为 40 个普通路由行；将该合并行展开为 GET `/api/admin/makeup-artists/list`、POST `/api/admin/makeup-artists`、PUT `/api/admin/makeup-artists/{id}`、DELETE `/api/admin/makeup-artists/{id}` 后，报告覆盖的“HTTP 方法 + 路径”集合与源码 44 个端点完全一致。未发现缺失端点，未发现重复的方法与路径组合。

因此差异不是源码缺少 Controller，而是报告将 Controller 总数写成 13。为使数字一致，未修改源码或历史报告。

### 3.2 Controller 数量口径

| 口径 | 数量 | 结果 |
|---|---:|---|
| `backend/src/main/java/com/photography/rental/controller` 下 Controller Java 文件 | 12 | 已静态枚举 |
| Controller 类 | 12 | 每个文件一个 `public class ...`，已核对 |
| HTTP API 端点 | 44 | 按方法级 HTTP mapping 注解静态统计 |
| 一个 Controller 对应多个端点 | 存在 | 例如 `AdminController` 17 个、`OrderController` 5 个 |

### 3.3 实际 Controller 清单与端点数

| Controller | 端点数 |
|---|---:|
| `AdminController` | 17 |
| `AdminMakeupArtistController` | 4 |
| `AdminPhotographerController` | 4 |
| `AuthController` | 2 |
| `CategoryController` | 1 |
| `EquipmentController` | 2 |
| `FileUploadController` | 1 |
| `MaintenanceRecordController` | 3 |
| `MakeupArtistController` | 2 |
| `OrderController` | 5 |
| `PhotographerController` | 2 |
| `UserController` | 1 |

合计：12 个 Controller，44 个端点。

### 3.4 实际端点清单

| Controller | 方法 | 路径 |
|---|---|---|
| `AdminController` | POST | `/api/admin/categories` |
| `AdminController` | PUT | `/api/admin/categories/{id}` |
| `AdminController` | DELETE | `/api/admin/categories/{id}` |
| `AdminController` | GET | `/api/admin/categories/list` |
| `AdminController` | GET | `/api/admin/charts` |
| `AdminController` | GET | `/api/admin/dashboard` |
| `AdminController` | POST | `/api/admin/equipment` |
| `AdminController` | PUT | `/api/admin/equipment/{id}` |
| `AdminController` | PUT | `/api/admin/equipment/{id}/stock` |
| `AdminController` | PUT | `/api/admin/equipment/images/{id}` |
| `AdminController` | GET | `/api/admin/equipment/list` |
| `AdminController` | PUT | `/api/admin/equipment/status/{id}` |
| `AdminController` | GET | `/api/admin/orders/{id}` |
| `AdminController` | PUT | `/api/admin/orders/approve/{id}` |
| `AdminController` | GET | `/api/admin/orders/list` |
| `AdminController` | PUT | `/api/admin/orders/reject/{id}` |
| `AdminController` | GET | `/api/admin/users/list` |
| `AdminMakeupArtistController` | GET | `/api/admin/makeup-artists/list` |
| `AdminMakeupArtistController` | POST | `/api/admin/makeup-artists` |
| `AdminMakeupArtistController` | PUT | `/api/admin/makeup-artists/{id}` |
| `AdminMakeupArtistController` | DELETE | `/api/admin/makeup-artists/{id}` |
| `AdminPhotographerController` | GET | `/api/admin/photographers/list` |
| `AdminPhotographerController` | POST | `/api/admin/photographers` |
| `AdminPhotographerController` | PUT | `/api/admin/photographers/{id}` |
| `AdminPhotographerController` | DELETE | `/api/admin/photographers/{id}` |
| `AuthController` | POST | `/api/auth/login` |
| `AuthController` | POST | `/api/auth/register` |
| `CategoryController` | GET | `/api/categories/list` |
| `EquipmentController` | GET | `/api/equipment/{id}` |
| `EquipmentController` | GET | `/api/equipment/list` |
| `FileUploadController` | POST | `/api/upload` |
| `MaintenanceRecordController` | GET | `/api/admin/maintenance/list` |
| `MaintenanceRecordController` | POST | `/api/admin/maintenance/create` |
| `MaintenanceRecordController` | PUT | `/api/admin/maintenance/status/{id}` |
| `MakeupArtistController` | GET | `/api/makeup-artists/{id}` |
| `MakeupArtistController` | GET | `/api/makeup-artists/list` |
| `OrderController` | GET | `/api/orders/{id}` |
| `OrderController` | PUT | `/api/orders/cancel/{id}` |
| `OrderController` | PUT | `/api/orders/complete/{id}` |
| `OrderController` | POST | `/api/orders/create` |
| `OrderController` | GET | `/api/orders/my` |
| `PhotographerController` | GET | `/api/photographers/{id}` |
| `PhotographerController` | GET | `/api/photographers/list` |
| `UserController` | GET | `/api/user/info` |

## 4. Git 工作区基线

以下数据采集于写入本报告前，全部为只读 Git 元数据检查结果：

| 指标 | 当前结果 | 历史基线 | 差异说明 |
|---|---|---|---|
| 当前分支 | `main` | `main` | 一致 |
| HEAD | `5a82eeeb7a46cd95ce676a10feccb628a92c47ea` | `5a82eeeb7a46cd95ce676a10feccb628a92c47ea` | 一致 |
| `origin/main` | `cc79e37a75c24ff6eb4bd328b8254c825599000b` | 未在本次用户提供基线中 | 已静态读取 |
| 与 `origin/main` | 领先 2，落后 0 | 领先 2 | 一致 |
| Modified 文件 | 48 | 48 | 一致 |
| Untracked 实际文件 | 194 | 193 或 194 | 写入 6.3.1 报告后为 194；本次检查前与 6.3.1 结束快照一致 |
| Staged 文件 | 0 | 0 | 一致 |
| Git status 总条目 | 242 | 6.3.1 结束快照 242 | 一致 |

`PHASE_6_3_1_REAL_API_TEST_PLAN.md` 当前为 Untracked 新文件。其新增是历史基线 193 与 6.3.1 结束快照 194 的已识别差异。写入本报告后已重新只读复核：Untracked 实际文件为 195，Git status 总条目为 243；本报告是该唯一新增差异。

未执行 add、commit、reset、checkout、restore、clean、stash、merge、rebase 或其他 Git 写操作。

## 5. 端口与进程检查

检查方式为只读 Windows TCP 连接枚举；未探测服务协议，未连接数据库，未停止或启动任何进程。空闲状态只代表本次检查时没有对应 TCP 记录，不能等同于后续可安全使用。

| 端口 | 当前状态 | PID / 进程 / 路径 | 连接记录 | 是否可能冲突 | 是否需人工确认 | 推荐处理 |
|---|---|---|---:|---|---|---|
| 8080 | 监听中 | 8236 / `java.exe` / `C:\Users\Q\.jdks\ms-21.0.11\bin\java.exe` | 1 条 LISTEN | 是，默认后端端口被占用 | 待用户确认 | 不停止、不共用；如批准隔离方案，后端使用 18080 |
| 5173 | 监听中，且 1 条本地连接 | 2916 / `node.exe` / `C:\Program Files\nodejs\node.exe` | 1 条 LISTEN + 1 条 ESTABLISHED | 是，默认前端端口被占用 | 待用户确认 | 不停止、不共用；前端使用 15173 |
| 3306 | 监听中，且多条本地连接 | 5796 / `mysqld.exe` / 进程路径不可见 | 1 条 LISTEN + 13 条 ESTABLISHED | 是，数据库服务活跃可见 | 待用户确认 | 不连接、不读取凭据、不推断数据安全性；仅人工授权后决定是否可连 |
| 18080 | 本次无 TCP 记录 | 无 | 0 | 当前无直接冲突 | 待用户确认 | 可作为候选端口，但批准后仍需在 B 阶段启动前复核 |
| 15173 | 本次无 TCP 记录 | 无 | 0 | 当前无直接冲突 | 待用户确认 | 可作为候选端口，但批准后仍需在 B 阶段启动前复核 |

3306 只记录监听与可见连接状态。未识别连接客户端身份，未读取数据库内容、账号、凭据或 schema，也未推断该服务是否可安全复用。进程路径不可见不表示进程不存在，只表示当前只读查询未获得该路径。

## 6. 隔离环境配置条件

### 6.1 后端数据库

- `application.yml` 将默认 profile 设为 `dev`，默认后端端口为 8080。
- `application-dev.yml` 中 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 均以 Spring 占位符注入，并带有本地默认值；具体默认凭据值未写入本报告。
- `application-prod.yml` 中 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 必须注入，无本地默认值。
- Spring 环境变量优先于配置文件默认值，静态机制支持通过环境变量覆盖数据库地址、用户名和密码。
- 实际可用账号、最小权限和注入安全性：未验证。

### 6.2 Flyway

- `backend/pom.xml` 配置 `flyway-maven-plugin`，版本为 13.13.0。
- 插件迁移位置显式指向 `backend/src/main/resources/db/schema`。
- 插件配置使用 `flyway_schema_history`，并设置 `baselineOnMigrate=false`、`cleanDisabled=true`、`createSchemas=false`、`mixed=false`、`outOfOrder=false`。
- 默认迁移文件为 `V1__initial_schema.sql`、`V2__resource_booking.sql`、`V3__personnel_soft_delete.sql`。
- 未发现 `application.yml`、`application-dev.yml` 或 `application-prod.yml` 配置 `spring.flyway.*`。
- Flyway Maven 插件可按机制通过插件参数注入目标 URL 和凭据，与应用数据源分离；但当前是否已准备独立 Flyway 账号及其权限：未验证。

### 6.3 JWT 与上传目录

| 配置 | dev 注入机制 | prod 注入机制 | 结论 |
|---|---|---|---|
| JWT_SECRET | `${JWT_SECRET:...}` | `${JWT_SECRET}` | 支持独立环境变量注入；dev 存在本地默认值，值未输出。安全注入方式未验证 |
| UPLOAD_DIR | `${UPLOAD_DIR:../uploads/}` | `${UPLOAD_DIR}` | 支持独立目录配置。专用测试上传目录未发现；既有 `uploads/` 目录存在 |

未输出 JWT 默认值、密码、Token 或其他秘密。

### 6.4 前端代理与 Playwright

- `frontend/vite.config.js` 中 `/api` 代理目标硬编码为 `http://localhost:8080`。
- `/uploads` 代理目标也硬编码为 `http://localhost:8080`。
- 当前 `frontend/vite.config.js` 的服务端口硬编码为 5173。
- 因此直接以 15173 启动仍会代理到 8080，必须人工批准后再修改代理机制或新增隔离配置。

Playwright 检查结果：

| 项目 | 结果 |
|---|---|
| `@playwright/test` 是否已安装 | 是，`frontend/node_modules/@playwright/test/package.json` 存在 |
| 已安装版本 | 1.65.2 |
| lockfile 锁定版本 | `@playwright/test`、`playwright`、`playwright-core` 均为 1.65.2 |
| 通用配置 | `frontend/playwright.config.js` 已存在 |
| 通用配置当前前端端口 | 4173 |
| 通用配置复用服务行为 | `reuseExistingServer: true` |
| 计划新增 spec | `frontend/e2e/phase63-real-api.spec.js` 不存在 |
| 计划新增配置 | `frontend/playwright.phase63.config.js` 不存在 |
| 后端独立测试配置 `application-test.yml` | main 与 test resources 下均不存在 |

通用 Playwright 配置不是计划中的 Phase 6.3 独立配置；其 `reuseExistingServer: true` 与 Phase 6.3.1 建议的快速失败、不复用未知服务不一致，不能直接视为隔离执行条件已满足。

## 7. 118 条测试资产核查

解析结果与 Phase 6.3.1 声明一致：共 118 条，无重复编号，无区间缺号，P0/P1/P2 总数一致。

| 分类 | 编号范围 | 条数 | P0 | P1 | P2 |
|---|---|---:|---:|---:|---:|
| 认证与权限 | A1-A16 | 16 | 14 | 2 | 0 |
| 公共资源 | PUB1-PUB10 | 10 | 0 | 8 | 2 |
| 器材租赁 | EQ1-EQ18 | 18 | 15 | 2 | 1 |
| 摄影师预约 | PH1-PH12 | 12 | 9 | 3 | 0 |
| 化妆师预约 | MA1-MA12 | 12 | 8 | 3 | 1 |
| 用户订单 | UO1-UO10 | 10 | 7 | 3 | 0 |
| 管理端 | ADM1-ADM30 | 30 | 8 | 20 | 2 |
| 文件上传 | UP1-UP10 | 10 | 2 | 7 | 1 |
| 合计 | - | 118 | 63 | 48 | 7 |

重复编号：无。缺失编号：无。

计划资产与边界核查：

| 资产/边界 | 报告计划 | 当前状态 |
|---|---|---|
| 新增真实 API spec | `frontend/e2e/phase63-real-api.spec.js` | 未创建 |
| 新增独立 Playwright 配置 | `frontend/playwright.phase63.config.js` | 未创建 |
| 独立数据库 | `photography_rental_phase6_test_20261210_01` | 名称是否已占用未验证；未创建、未连接 |
| 独立后端端口 | 18080 | 当前无 TCP 记录；使用仍待批准 |
| 独立前端端口 | 15173 | 当前无 TCP 记录；使用仍待批准 |

本阶段未创建测试文件、数据库、目录或执行测试。

## 8. 人工确认清单

以下项目均为“待用户确认”，不得因本报告的检查结果自动授权。

| 序号 | 确认项 | 状态 | 关键前置信息 |
|---:|---|---|---|
| 1 | 8080、5173 现有进程是否保留 | 待用户确认 | 当前分别由 `java.exe` PID 8236、`node.exe` PID 2916 占用；本阶段未停止 |
| 2 | 3306 对应数据库服务是否允许后续连接 | 待用户确认 | 当前 `mysqld.exe` PID 5796 监听且有活跃本地连接；本阶段未连接 |
| 3 | 是否批准创建专用数据库 | 待用户确认 | 需后续在授权范围内创建 |
| 4 | 专用数据库名称 `photography_rental_phase6_test_20261210_01` 是否未占用 | 待用户确认 | 本阶段禁止连接数据库，占用状态未验证 |
| 5 | 是否具备最小权限独立测试数据库账号 | 待用户确认 | 配置机制支持账号注入；实际账号和权限未验证 |
| 6 | 是否批准 Flyway V1→V3 迁移 | 待用户确认 | V1、V2、V3 文件静态存在；未执行迁移 |
| 7 | 是否批准必要的受控 fixture UPDATE | 待用户确认 | 涉及 UP7、UP10 等破坏/恢复风险场景；未执行 |
| 8 | 是否具备独立 JWT_SECRET 的安全注入方式 | 待用户确认 | 后端机制支持环境变量注入；实际注入方式未验证 |
| 9 | 是否具备独立 UPLOAD_DIR 的配置方式 | 待用户确认 | 后端机制支持环境变量注入；专用目录尚未创建 |
| 10 | 是否批准新增两个 Playwright 测试文件 | 待用户确认 | 两个计划文件当前均不存在 |
| 11 | 是否批准使用 18080、15173 | 待用户确认 | 本次检查时均无 TCP 记录，仍需人工授权 |
| 12 | 是否批准修改 Vite 代理目标以适配隔离环境 | 待用户确认 | 当前 `/api`、`/uploads` 均硬编码 8080 |
| 13 | 测试数据是否默认保留，后续清理另行授权 | 待用户确认 | 本阶段未创建数据，未授权自动清理 |

## 9. 风险、阻塞项与建议

### 9.1 阻塞项

1. 人工确认清单 13 项全部未授权。
2. 专用数据库占用状态、账号权限、Flyway 凭据分离和迁移授权均未验证或未批准。
3. 专用 JWT_SECRET、UPLOAD_DIR 和测试账号密码的实际安全注入方式未验证。
4. 两个 Phase 6.3 Playwright 文件尚未获得创建授权。
5. Vite 代理目标仍硬编码 8080，未获得隔离环境修改授权。

### 9.2 风险

1. 端口空闲具有时间敏感性；18080、15173 当前空闲不能保证 Phase 6.3.2-B 启动时仍空闲。
2. 3306 的活跃连接和监听状态不能用于判断数据库可否安全复用；必须由用户明确授权范围。
3. Phase 6.3.1 报告中的“13 个 Controller”与实际 12 个不一致，后续报告若沿用会继续放大口径误差。
4. 当前工作区有 48 个 Modified 文件和大量 Untracked 文件，未暂存或提交。为保持可追溯性，本阶段未执行任何 Git 写操作。
5. UP7、UP10 等用例依赖受控 fixture UPDATE，会产生需要人工恢复或另行清理的数据，不能默认执行。
6. 通用 Playwright 配置允许复用已存在服务；直接使用它可能命中非隔离的 5173、4173 或 8080 服务。
7. Flyway `cleanDisabled=true` 是积极保护，但仍不能替代专用库、独立账号和人工迁移授权。

### 9.3 建议

1. 修正 Phase 6.3.1 报告时仅在获得明确授权后执行；可将“13 个 Controller”改为“12 个 Controller、44 个端点”，并说明化妆师管理端 4 端点合并行导致表格行数为 40。
2. 用户完成人工确认清单后，再进入 Phase 6.3.2-B。
3. B 阶段启动前重新只读复核五个端口，确认 18080、15173 仍无监听。
4. 数据库操作限定在专用库，使用最小权限账号；Flyway 凭据与应用凭据分离。
5. Playwright 新文件使用独立 testMatch、单 worker、不复用现有服务，并只读取运行时注入的地址与账号变量。
6. 测试数据按用户决定默认保留；清理必须另行授权。

## 10. 最终结论

Phase 6.3.2-A 已完成前置条件核查、报告一致性复核和人工授权清单整理。Controller 差异已查明：源码实际为 12 个 Controller 和 44 个端点；Phase 6.3.1 报告中的“13 个 Controller”是文档统计错误，而 44 个端点覆盖本身一致。

当前不具备进入 Phase 6.3.2-B 的完整条件。所有数据库、迁移、fixture、凭据、目录、新增测试文件、端口和代理修改事项均保持待人工确认，不能自动视为已授权。等待用户人工验收和下一步指令。
