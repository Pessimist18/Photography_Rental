# Phase 6.3.0 真实联调环境准备与安全边界复核

复核时间：2026-12-10 14:31:18 +08:00  
项目路径：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental`  
执行边界：只读取代码、配置、历史报告、Git 元数据和 TCP 监听元数据；不连接数据库，不执行 SQL，不运行 Flyway，不创建/删除数据库，不启动/停止服务，不运行测试，不修改业务代码或配置。  
新增边界：本文件是本次复核唯一新增文件；交付前已确认同名文件不存在。

## 1. 必读文件核对

全部 15 个必读文件均存在，均已读取，没有覆盖或重命名。

| 状态 | 文件 |
|---|---|
| 存在并读取 | `PHASE_6_CURRENT_PROJECT_STATUS.md` |
| 存在并读取 | `PHASE_6_3_0_ENVIRONMENT_AUDIT.md` |
| 存在并读取 | `PHASE_6_HANDOVER_REPORT.md` |
| 存在并读取 | `PHASE_6_2_IMPLEMENTATION_REPORT.md` |
| 存在并读取 | `PHASE_6_2_FRONTEND_VISUAL_AUDIT.md` |
| 存在并读取 | `README.md` |
| 存在并读取 | `docs/DATABASE_MIGRATION_GUIDE.md` |
| 存在并读取 | `docs/DEVELOPMENT_BASELINE.md` |
| 存在并读取 | `backend/src/main/resources/application.yml` |
| 存在并读取 | `backend/src/main/resources/application-dev.yml`，敏感默认值读取时脱敏 |
| 存在并读取 | `backend/src/main/resources/application-prod.yml`，敏感值读取时脱敏 |
| 存在并读取 | `.github/workflows/ci.yml`，CI 服务凭据读取时脱敏 |
| 存在并读取 | `backend/pom.xml` |
| 存在并读取 | `frontend/package.json` |
| 存在并读取 | `frontend/playwright.config.js` |

证据：本节文件清单由 `Test-Path`、`Get-Item` 和 `Get-Content` 核对；不存在替代文件，也没有新建任何输入文件。

## 2. 历史环境报告对比

| 报告 | 记录的工作区 | 记录的运行状态 | 与本轮复核的关系 |
|---|---|---|---|
| `PHASE_6_3_0_ENVIRONMENT_AUDIT.md` | 105 个 status 条目、48 Modified、57 Untracked、0 Staged | 8080/5173 未监听；3306 MySQL 可连接；6379 未监听 | 这是该报告创建前快照；当时报告还未加入工作区。其“dev 默认密码与实际凭据不一致”的结论被后续交接报告纠正 |
| `PHASE_6_HANDOVER_REPORT.md` | 106 个 status 条目、48 Modified、58 Untracked、0 Staged；报告加入后 107 | 8080/5173 未监听；MySQL 3306 在线；6379 未监听 | 该报告修正了默认凭据失配结论，并说明实测默认凭据可连接，但不输出凭据。当前不能在不连接数据库的情况下复验该历史结论 |
| `PHASE_6_CURRENT_PROJECT_STATUS.md` | 报告创建前 107 个 status 条目、48 Modified、59 Untracked status 条目、191 个 untracked 文件、0 Staged；报告创建后 108/48/60/192 | 未连接数据库、未启动服务，运行状态标记待确认 | 记录了 E2E 10/11 差异；本轮更正为当前实际有 11 个顶层用例，该旧结论不准确 |
| 本次复核 | 报告创建前 108 个 status 条目、48 Modified、60 Untracked status 条目、192 个 untracked 文件、0 Staged | 8080/5173/3306 监听，6379 未监听 | 与用户给出的 191 是“上一轮报告创建前”的数量一致；当前因上一轮报告已存在，实际为 192 |

关键历史差异：

1. 历史报告的 Git 计数差异主要来自每轮新增报告本身，不是历史文件被清理。
2. 8080 和 5173 从“未监听”变为当前监听，是重要环境变化。
3. 两份历史报告对 dev 默认数据库凭据是否可用的结论相反；本次因禁止连接数据库，不能裁决，保持待人工确认。
4. 当前 E2E 数量差异已在第 7 节更正：历史 11/11 与当前 spec 的 11 个顶层用例一致。

## 3. 当前 Git 状态对比

### 3.1 阶段开始前快照

采集命令：`git status --porcelain=v1 --branch`、`git ls-files --others --exclude-standard`、`git rev-parse HEAD`。采集时间：2026-12-10 14:27:51 +08:00。

| 指标 | 用户基线 / 上一轮报告后预期 | 当前实际 | 结论 |
|---|---:|---:|---|
| 分支 | `main` | `main` | 一致 |
| HEAD | `5a82eeeb7a46cd95ce676a10feccb628a92c47ea` | `5a82eeeb7a46cd95ce676a10feccb628a92c47ea` | 一致 |
| 领先 origin/main | 2 | `+2 -0` | 一致 |
| 总 status 条目 | 108 | 108 | 一致 |
| Modified | 48 | 48 | 一致 |
| Untracked status 条目 | 60 | 60 | 一致 |
| Untracked 实际文件 | 192 | 192 | 一致；提示中的 191 是上一轮报告创建前数量 |
| Staged | 0 | 0 | 一致 |

### 3.2 保护结论

本次未执行 `git reset`、`git checkout`、`git restore`、`git clean`、`git stash`、`git add`、`git commit`、`git push`，未删除、覆盖或重命名历史文件，未清理 `uploads/`。阶段开始时基线完全一致，无需差异处理。

## 4. 数据库配置与隔离分析

### 4.1 配置结论

| 检查项 | 结论 | 证据 |
|---|---|---|
| 默认 profile | `dev` | `application.yml: spring.profiles.default: dev` |
| dev 默认数据库目标 | `jdbc:mysql://localhost:3306/photography_rental` | `application-dev.yml` datasource url 默认值 |
| 独立 `application-test.yml` | 不存在 | 文件系统检查 `application-test_exists=False` |
| 独立 test profile | 不存在 | resources 目录只有 `application.yml`、`application-dev.yml`、`application-prod.yml` 和非 Spring profile 的 SQL 目录 |
| JDBC URL 环境变量覆盖 | 可以；变量为 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` | `application-dev.yml` 和 `application-prod.yml` 使用 `${DB_URL}` 等占位符 |
| 业务数据库连接保护 | 后端运行时没有强制 schema 名称守卫；保护依赖 Phase 6.3 启动前的环境变量检查与人工确认。数据库集成测试另有强制前缀守卫 | `application-dev.yml`；`backend/src/test/java/com/photography/rental/db` |
| CI 隔离 schema | CI 创建 `photography_rental_phase2_ci_main`、`phase3_ci_main`、`phase4_ci_main`、`phase5_ci_main` 四个独立库 | `.github/workflows/ci.yml` “Create isolated test schemas” |
| 集成测试 schema 确认 | 从 `PHASE2/3/4/5_TEST_DB_URL` 提取 database name；校验必须以对应 `photography_rental_phaseN_test_` 或 `phaseN_ci_` 开头，否则拒绝执行 | `DatabaseMigrationIntegrationTest.java`、`OrderDetailDatabaseIntegrationTest.java`、`Phase4BusinessIntegrationTest.java`、`Phase4OrderRollbackIntegrationTest.java`、`Phase5BusinessIntegrationTest.java` |
| Flyway 实际执行入口 | Maven 插件显式执行 `mvn -B flyway:migrate`；默认位置 `db/schema`，版本表 `flyway_schema_history` | `backend/pom.xml` flyway-maven-plugin 配置 |
| 应用启动自动迁移 | 不会。`pom.xml` 没有 Spring Boot Flyway runtime starter；五个数据库集成测试显式设置 `spring.flyway.enabled=false`，迁移由 CI/人工先行执行 | `backend/pom.xml` 依赖列表；五个 db 测试 `DynamicPropertySource` |
| Flyway 安全参数 | `baselineOnMigrate=false`、`cleanDisabled=true`、`outOfOrder=false`、`mixed=false`、`validateMigrationNaming=true` | `backend/pom.xml` |
| 当前 shell 数据库环境变量 | `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`FLYWAY_URL`、`FLYWAY_USER`、`FLYWAY_PASSWORD`、`PHASE2/3/4/5_DB_TEST` 及对应 URL 均未设置 | 进程环境变量存在性检查；只记录是否存在，不输出值 |

### 4.2 Phase 6.3 专用数据库命名方案

本节只是方案；本轮没有创建数据库。

**首选名称：`photography_rental_phase6_test_20261210_01`**

方案要求：

1. 完全不使用业务库 `photography_rental`。
2. 不复用历史 Phase 2/3/4/5 业务测试库或 CI 库。
3. 不删除、重命名或清理任何已有库。
4. 初始化顺序固定：人工确认名称未占用 -> 人工批准创建 -> 只执行默认 Flyway `V1 -> V2 -> V3` -> 只读核对 `flyway_schema_history` 和 11 张业务表。
5. 不把 `db/demo/V100__personnel_demo_seed.sql` 放入默认迁移路径，不自动注入演示人员。
6. 测试数据通过受控、可审计的 fixture 流程创建：先用 `/api/auth/register` 创建普通用户，再只在测试库执行一次受控角色提升创建管理员；业务资源尽量通过管理 API 创建。
7. 所有 DDL/DML 只允许作用于上述专用库；每条非 API 初始化操作记录时间、目的、影响表和执行人。
8. 清理独立进行：先导出并哈希备份，再等待人工明确批准，才允许删除专用库和专用上传目录。本轮不执行清理。

若创建时发现首选名已被占用，不得覆盖或复用；必须人工改用下一个只增后缀的名称，例如 `photography_rental_phase6_test_20261210_02`。因本次禁止连接数据库，名称是否已占用为待确认。

### 4.3 测试启动环境变量方案

真实联调启动前必须在新的进程作用域显式设置以下变量；本报告只列名称，不列值：

- `DB_URL`：必须精确指向 Phase 6.3 专用库。
- `DB_USERNAME`、`DB_PASSWORD`：使用人工确认的测试凭据。
- `JWT_SECRET`：至少 32 字节的专用随机测试 secret。
- `UPLOAD_DIR`：独立的 Phase 6.3 上传目录，不能指向仓库内 `uploads/`。
- `FRONTEND_DIST_DIR`、`CORS_ALLOWED_ORIGINS`：按实际启动方式确认或留空。
- `ORDER_STATUS_REFRESH_INTERVAL`：如需状态流转测试，可保持默认 60 秒或显式调整测试周期。

启动前后端进程后，先只读确认 `DATABASE()`、`flyway_schema_history` 版本和表清单，再允许测试写入。当前阶段不执行这些命令。

## 5. 凭据安全检查

### 5.1 后端凭据来源

| 检查项 | 结论 | 证据 |
|---|---|---|
| dev 数据库密码 | 由 `DB_PASSWORD` 覆盖；存在字面本地默认值 | `application-dev.yml`。本报告不输出默认值 |
| prod 数据库密码 | 仅来自 `DB_PASSWORD`，无默认值 | `application-prod.yml` |
| JWT secret | dev 存在本地便利默认值；prod 仅来自 `JWT_SECRET` | `application-dev.yml`、`application-prod.yml`。本报告不输出值 |
| 生产拒用默认值 | `ProductionConfigurationValidator` 在 `prod` profile 下拒绝缺失生产变量、开发默认数据库密码、开发默认 JWT secret、非法上传目录和非法 CORS | `backend/src/main/java/com/photography/rental/config/ProductionConfigurationValidator.java` |
| 当前 shell 凭据 | `DB_PASSWORD`、`JWT_SECRET`、Flyway 和 Phase 数据库测试变量均未设置 | 进程环境变量存在性检查，仅记录 boolean |
| 当前 8080 进程凭据 | 未检查。读取进程环境可能暴露敏感值，且当前禁止干预服务，因此其生效数据库目标待确认 | PID 7840 进程监听检查 |

### 5.2 前端与仓库敏感文件

| 检查项 | 结论 | 证据 |
|---|---|---|
| 前端密码保存 | 未发现保存密码；登录后保存 token 和用户展示字段到 `localStorage` | `frontend/src/store/user.js`、`frontend/src/api/request.js` |
| Token 保存位置 | `localStorage` 的 `token` key；这不是密码泄露，但存在 XSS 场景下的 token 窃取风险 | `frontend/src/store/user.js` |
| 根目录 `.env` | 当前不存在 `.env`、`.env.local`、`.env.production` | 文件系统检查 `NO_ROOT_ENV_FILES` |
| `.env` 忽略规则 | `.env` 和 `.env.*` 被忽略，`.env.example` 被例外保留 | `.gitignore:16-18`；`git check-ignore -v` 三项均命中 |
| HEAD 已提交资源配置 | HEAD 只跟踪 `backend/src/main/resources/application.yml`；`application-dev.yml` 和 `application-prod.yml` 当前为 untracked | `git ls-tree -r --name-only HEAD backend/src/main/resources`、当前 Git status |
| 已提交真实密钥 | 未发现生产真实密钥证据。tracked 源码/CI 中存在 password/secret/token 相关代码标识，但这是认证实现和 CI service 配置，不是业务生产凭据。不能通过静态检查证明所有历史对象都不含敏感值 | `git grep -c -I -i` 只统计匹配文件与行数，不输出值 |
| untracked 本地默认值 | `application-dev.yml` 有 2 个 secret/password 相关配置；`ProductionConfigurationValidator.java` 有 13 处用于拒绝开发默认值的常量。不输出内容 | Select-String masked count |

### 5.3 日志风险

未发现直接把 password、secret 或 token 写入 `log.*`、`console.*` 或 `System.out` 的语句。dev 配置启用 MyBatis SQL stdout；这可能输出 SQL 与绑定参数，虽然 JWT secret 不是 SQL 参数，但仍不适合生产或含敏感数据的联调环境。prod 使用 no-op SQL logger。

证据：`rg` 敏感日志模式无匹配；`application-dev.yml` 的 `log-impl` 与 `application-prod.yml` 的 no-op logger 配置。

## 6. 服务与端口检查

采集命令：`Get-NetTCPConnection -LocalPort ... -State Listen`、`Get-Process`、`Get-CimInstance Win32_Process`。只读取监听与进程元数据，未访问 HTTP 服务，未连接数据库，未停止或重启进程。

| 端口 | 当前状态 | PID | 进程 | 归属判断 | 联调影响 |
|---|---|---:|---|---|---|
| 8080 | 监听 `:::8080` | 7840 | `java`，OpenJDK Platform binary | 命令行 classpath 指向本项目 `backend/target/classes`，主类为 `com.photography.rental.PhotographyRentalApplication`，由 IntelliJ agent 启动；高概率属于本项目 | 高冲突；不得复用现有 8080 服务进行真实联调 |
| 5173 | 监听 `::1:5173`，另有 1 个 established 连接 | 3224 | `node`，Node.js JavaScript Runtime | 命令行指向本项目 `frontend/node_modules/.../vite.js`；高概率属于本项目 Vite dev server | 高冲突；Playwright 与人工浏览器测试不得复用未知状态的 dev server |
| 3306 | 监听 `:::3306`，另有 13 个 established 连接 | 5796 | `mysqld` | 本机 MySQL 服务；与项目历史报告一致 | Phase 6.3 只允许通过专用库访问；当前 13 个连接归属未确认 |
| 6379 | 无监听 | 无 | 无 | Redis 未运行 | 项目未发现 Redis 实际业务依赖；不阻断，但需后续确认懒连接行为 |

补充时间：

- 8080 进程启动时间：2026-12-10 14:10:00。
- 5173 进程启动时间：2026-12-10 14:10:08。
- 3306 进程启动时间：进程元数据不可读，待确认。
- 复核时间：2026-12-10 14:31:18 +08:00。

重要风险：8080 进程使用 `C:\Users\Q\.jdks\ms-21.0.11\bin\java.exe`，而 `backend/pom.xml` 要求 Java 17；Java 21 可以运行 Java 17 编译产物，但不是当前声明的开发运行时。该进程从 `target/classes` 启动，可能不是当前源码的最新构建，且其数据库目标未知。由于默认 profile 是 dev，若启动时未覆盖 `DB_URL`，它可能连接业务库。当前规则禁止停止它，必须由人工确认并决定处理。

## 7. 测试资产审计与 E2E 数量差异结论

### 7.1 Playwright E2E

| 检查项 | 当前事实 | 证据 |
|---|---|---|
| spec 文件数量 | 1 个：`frontend/e2e/phase5.spec.js` | `Get-ChildItem frontend/e2e` |
| 顶层 `test()` 声明 | 11 个 | 对 spec 的 `^\s*test\('` 字面统计；行号 324、337、347、365、376、390、407、419、456、486、494 |
| `test.describe` | 0 | spec 正则统计 |
| `test.each` | 0 | spec 正则统计 |
| 动态 for 循环生成用例 | 0 个顶层 for | spec 正则统计 |
| Playwright project | 1 个：`chromium` | `frontend/playwright.config.js` |
| workers | 1 | `fullyParallel:false`、`workers:1` |
| baseURL | `http://127.0.0.1:4173` | `frontend/playwright.config.js` |
| webServer | 本地启动 Vite `127.0.0.1:4173`，`reuseExistingServer:true` | `frontend/playwright.config.js` |
| Mock 边界 | spec 通过 `page.route('**/api/**')` 安装 API mock；不是真实后端联调 | `frontend/e2e/phase5.spec.js` mock 安装与路由拦截 |

当前 11 个用例标题：

1. 普通用户可以通过登录页登录。
2. 普通用户可以浏览器材列表。
3. 普通用户可以从器材详情创建订单并进入订单列表。
4. 普通用户可以查看订单详情和下单快照。
5. 普通用户可以取消待审核订单。
6. 管理员可以通过登录页进入管理后台。
7. 管理员可以查看包含用户信息和快照的订单详情。
8. 管理员可以新增、编辑器材并调整库存。
9. 管理员可以新增、编辑和删除未被引用的分类。
10. 未登录用户访问管理页面会被重定向到登录页。
11. 普通用户访问管理页面会被重定向到首页。

**E2E 数量差异结论更正**：历史 `11/11` 与当前静态资产一致。上一轮 `PHASE_6_CURRENT_PROJECT_STATUS.md` 写“10 个顶层 test 声明”是统计错误，不是测试被删除或合并的证据。spec 和 config 均为 untracked，没有 Git 提交历史；但当前文件包含完整 11 个声明，且 Playwright 忽略目录 `frontend/test-results/.last-run.json` 在 2026-12-10 13:38:51 记录 `status:"passed"`、`failedTests:[]`。本轮未运行 Playwright，该文件只能作为历史运行佐证，不能替代当前复跑。

历史来源：`PHASE_6_1_IMPLEMENTATION_REPORT.md` 记录 `11 passed, 0 failed`；`PHASE_6_2_IMPLEMENTATION_REPORT.md` 记录 `11 passed / 0 failed`；`PHASE_6_HANDOVER_REPORT.md` 多处记录 11 条 Mock 用例；`README.md` 写 11 条浏览器链路。

### 7.2 前端单元测试

| 文件 | 顶层 test 数 | 覆盖 |
|---|---:|---|
| `frontend/src/api/requestError.test.js` | 5 | 409 后端消息、401/403 统一消息、500 隐藏细节、认证请求识别、避免重复提示 |
| `frontend/src/utils/orderRules.test.js` | 3 | 用户取消 PENDING、归还 RENTING/OVERDUE、管理员审批 PENDING |
| 合计 | 8 | 与历史 `npm test` 8/8 的静态数量一致；本轮未重跑 |

### 7.3 后端测试

来源：`backend/src/test/java/com/photography/rental` 的文件与 `@Test` 统计。

| 类别 | 文件数 | `@Test` 数 | 说明 |
|---|---:|---:|---|
| `common` | 5 | 14 | 全局异常、JWT、订单状态规则、分页、上传校验 |
| `config` | 5 | 39 | 生产配置、安全、SPA fallback、管理删除安全 |
| `controller` | 3 | 12 | 认证校验、上传、订单详情权限 |
| `db` | 5 | 27 | 迁移、订单详情、Phase 4 并发/回滚、Phase 5 器材分类 |
| `dto` | 1 | 5 | 注册校验 |
| `service` | 4 | 19 | 文件存储、器材容量、订单详情、用户服务 |
| 合计 | 23 | 116 | 数据库测试默认受环境变量条件跳过 |

数据库集成测试启用条件：

1. `DatabaseMigrationIntegrationTest` 需要 `PHASE2_DB_TEST=true` 和 `PHASE2_TEST_DB_URL`。
2. `OrderDetailDatabaseIntegrationTest` 需要 `PHASE3_DB_TEST=true` 和 `PHASE3_TEST_DB_URL`。
3. `Phase4BusinessIntegrationTest`、`Phase4OrderRollbackIntegrationTest` 需要 `PHASE4_DB_TEST=true` 和 `PHASE4_TEST_DB_URL`。
4. `Phase5BusinessIntegrationTest` 需要 `PHASE5_DB_TEST=true` 和 `PHASE5_TEST_DB_URL`。
5. URL 中的 database name 必须匹配对应 Phase 前缀，否则测试主动失败。
6. 测试上下文显式关闭 Spring Flyway 自动迁移。

### 7.4 CI 测试数据库边界

`.github/workflows/ci.yml` 的 MySQL service 只属于 CI job；四个 schema 互不共享，每个库先显式执行 Flyway migrate 两次，再运行对应数据库集成测试。前端 job 只执行 `npm ci`、`npm test`、`npm run build`、安装 Chromium 和 Playwright E2E，不连接数据库。CI 配置存在不等于当前 CI 已通过。

## 8. Phase 6.3 真实联调测试方案

### 8.1 执行前置条件

1. 人工确认并处理当前 8080 Java 进程与 5173 Vite 进程；在获得明确处置决定前，不得复用，也不得由自动化停止。
2. 人工批准创建第 4.2 节专用数据库，并确认名称未被占用。
3. 人工批准 Flyway 只执行默认 `V1 -> V2 -> V3`；禁止执行 `db/migration`、`db/seed`、`db/demo` 下的历史/可选 SQL。
4. 使用新进程作用域设置 `DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET/UPLOAD_DIR`；不得继承当前未知状态的 8080 进程。
5. 启动后先只读确认 `DATABASE()` 是专用库、`flyway_schema_history` 为 1/2/3、11 张业务表存在。
6. 真实 API 测试使用独立 spec/配置，不调用 `installApiMocks`；原 Mock E2E 保持原样。
7. 数据库断言只允许 `SELECT` / information_schema 读取；测试写入只允许业务 API 和已批准的 fixture 操作。

### 8.2 fixture 与数据追踪

固定测试标识统一使用 `phase63_` 前缀。

1. 通过 `POST /api/auth/register` 创建 `phase63_user` 和 `phase63_admin_candidate`，密码只使用运行时测试 secret 占位符，不写入报告。
2. 在专用测试库执行一次受控 SQL：将 `phase63_admin_candidate` 的 `role` 提升为 `ADMIN`。记录执行时间、目标库、目标用户名、SQL 目的。
3. 再创建 `phase63_disabled`，并受控将 `status` 置为 0，用于禁用用户/旧 token 测试。
4. 管理员登录后通过管理 API 创建分类、器材、摄影师、化妆师；不使用历史业务数据。
5. 测试时间和金额固定：
   - 远期器材/人员预约：`2030-03-01 09:00:00` 到 `2030-03-01 18:00:00`。
   - 归还流转：动态生成 `now + 2 seconds` 到 `now + 2 hours`，管理员审批后等待订单定时任务进入 `RENTING`，最长等待 70 秒。
6. 金额口径按后端实现：同日 09:00-18:00 为 1 天；`totalAmount = dailyPrice * days * quantity`，器材押金按数量乘算，人员数量固定 1，`actualAmount = totalAmount + depositAmount`。
7. 每个用例结束只做只读数据库断言；不逐用例清库。整个专用库和专用上传目录只能在人工验收后统一备份并批准清理。

### 8.3 响应与数据库断言约定

- 成功：HTTP 200，`Result.code=200`，`message="success"`，业务数据在 `data`。
- 业务错误：HTTP 状态与 `Result.code` 对应，常见为 400/401/403/404/409/500。
- 认证错误由 `RestAuthenticationEntryPoint` 返回 401；管理接口越权由 `RestAccessDeniedHandler` 返回 403。
- 分页响应：`data.records`、`data.total`、`data.page`、`data.size`。
- 时间请求格式：`yyyy-MM-dd HH:mm:ss`。
- “无数据库变化”通过目标表行数和关键行状态前后对比确认。
- 所有清理默认保留到隔离库终审；需要删除时必须人工批准，不执行自动 `DROP`/`TRUNCATE`。

### 8.4 A. 认证与权限

| ID | 接口 / 方法 | 前置条件 | 请求数据 | 预期响应 | 数据库预期变化 | 清理要求 | 风险 |
|---|---|---|---|---|---|---|---|
| A1 | `POST /api/auth/login` | `phase63_admin` 已创建且启用 | `{username:"phase63_admin",password:<TEST_SECRET>}` | 200；`data` 有 token、userId、username、role=ADMIN；realName 可为 null | 无写入 | token 只留在测试进程内存 | 中 |
| A2 | `POST /api/auth/login` | 用户存在 | 正确用户名 + 错误密码 | 401；`用户名或密码错误` | 无写入 | 无 | 中 |
| A3 | `GET /api/user/info` | 有效登录后篡改签名 | `Authorization: Bearer <invalid-token>` | 401 JSON | 无写入 | 无 | 高 |
| A4 | `GET /api/user/info` | 后端使用短过期 `JWT_EXPIRATION_MS` 启动，登录后等待过期 | 过期 token | 401 JSON | 无写入 | 结束后恢复正式测试进程配置 | 高 |
| A5 | `GET /api/user/info` | 无 token | 不带 Authorization | 401 JSON | 无写入 | 无 | 中 |
| A6 | `GET /api/admin/dashboard` | `phase63_user` 登录 | USER token | 403；`没有权限访问` | 无写入 | 无 | 高 |
| A7 | `GET /api/admin/dashboard` | ADMIN token | 无 body | 200；`totalOrders`、`totalEquipment`、`totalUsers`、`pendingOrders`、`recentOrders` | 无写入 | 无 | 中 |

补充认证用例：禁用用户登录应 403；禁用前签发的旧 token 访问受保护接口应 401，因为 JWT filter 会重新加载用户状态。两项均无业务表写入。

### 8.5 B. 器材租赁

| ID | 接口 / 方法 | 前置条件 | 请求数据 | 预期响应 | 数据库预期变化 | 清理要求 | 风险 |
|---|---|---|---|---|---|---|---|
| B1 | `GET /api/equipment/list` | 分类和上架器材已建 | 可选 `keyword=phase63`、`categoryId` | 200；只含 `ON_SALE`，返回 `availableStock` | 无写入 | 无 | 低 |
| B2 | `GET /api/equipment/{id}` | B1 器材存在 | path id | 200；字段与库中快照一致 | 无写入 | 无 | 低 |
| B3 | `POST /api/orders/create` | USER token；器材日租金 100、押金 50、容量 3 | `{startTime,endTime,remark,items:[{resourceType:"EQUIPMENT",resourceId,quantity:2}]}` | 200；`Order.status=PENDING`；total=200、deposit=100、actual=300 | `order` +1；`order_item` +1；`schedule` BOOKED +1；不递减 `available_stock` | 保留订单 ID | 高 |
| B4 | `POST /api/orders/create` | 器材容量 1，目标时段已被 quantity=1 占用 | 同一时段 quantity=1 | 409；容量不足；HTTP/Result code 一致 | order/order_item/schedule 无变化 | 无 | 高 |
| B5 | `POST /api/orders/create` | 器材容量 1，另一用户已预约同一重叠时段 | 重叠时段 quantity=1 | 409；容量不足 | 无新行 | 无 | 高 |
| B6 | `PUT /api/orders/cancel/{id}` | 订单属主 token；订单 PENDING | path id | 200；`data:null` | `order.status=CANCELLED`；关联 `schedule.status=CANCELLED` | 保留 | 高 |
| B7 | `PUT /api/admin/orders/approve/{id}` | ADMIN token；订单 PENDING | path id | 200 | `order.status=PAID`；关联 schedule 保持 BOOKED | 保留 | 高 |
| B8 | `PUT /api/orders/complete/{id}` | 动态近未来订单已 PAID，等待定时任务转 RENTING | path id | 200 | `order.status=COMPLETED`；schedule 变 ACTIVE 后 COMPLETED | 保留 | 高 |
| B9 | `POST /api/orders/create` | B6 的重叠档期已 CANCELLED | 同一用户/资源/时段再次下单 | 200 新订单 | 新 order/order_item/schedule；旧 CANCELLED 不占用容量 | 保留 | 高 |

### 8.6 C. 摄影师预约

| ID | 接口 / 方法 | 前置条件 | 请求数据 | 预期响应 | 数据库预期变化 | 清理要求 | 风险 |
|---|---|---|---|---|---|---|---|
| C1 | `GET /api/photographers/list` | 管理员创建 AVAILABLE 摄影师 | 可选 `keyword=phase63` | 200；仅 AVAILABLE | 无写入 | 无 | 低 |
| C2 | `GET /api/photographers/{id}` | 摄影师存在 | path id | 200；name/dailyPrice/deposit/status 一致 | 无写入 | 无 | 低 |
| C3 | `POST /api/orders/create` | USER token；摄影师 500/day、押金 100 | item 为 `PHOTOGRAPHER`、resourceId、quantity=1 | 200；total=500、deposit=100、actual=600 | order/order_item/schedule 各 +1；schedule BOOKED | 保留 | 高 |
| C4 | `POST /api/orders/create` | C3 摄影师已 BOOKED 同一重叠时段 | 另一 USER token 预约同一摄影师 | 409；档期冲突 | 无新行 | 无 | 高 |
| C5 | `PUT /api/orders/cancel/{id}` | PENDING 摄影师订单属主 | path id | 200 | order CANCELLED；schedule CANCELLED | 保留 | 高 |
| C6 | `PUT /api/admin/orders/approve/{id}`、`PUT /api/admin/orders/reject/{id}` | 两个独立 PENDING 摄影师订单 | path id | 200 | approve：order PAID、schedule BOOKED；reject：order CANCELLED、schedule CANCELLED | 保留 | 高 |

### 8.7 D. 化妆师预约

化妆师用例与摄影师一一对应，仅替换资源类型和表：

| ID | 接口 / 方法 | 关键差异 | 预期 | 数据库预期变化 |
|---|---|---|---|---|
| D1 | `GET /api/makeup-artists/list` | 可选 keyword | 200；仅 AVAILABLE | 无写入 |
| D2 | `GET /api/makeup-artists/{id}` | path id | 200；字段一致 | 无写入 |
| D3 | `POST /api/orders/create` | `resourceType:"MAKEUP_ARTIST"`，quantity=1 | 200；total=500、deposit=100、actual=600 | order/order_item/schedule 各 +1 |
| D4 | `POST /api/orders/create` | 同一化妆师同一重叠时段，另一用户 | 409 | 无新行 |
| D5 | `PUT /api/orders/cancel/{id}` | PENDING 且属主 | 200 | order 与 schedule 均 CANCELLED |
| D6 | `PUT /api/admin/orders/approve/{id}`、`PUT /api/admin/orders/reject/{id}` | 两个独立 PENDING 订单 | 200 | approve 后 PAID/BOOKED；reject 后 CANCELLED/CANCELLED |

### 8.8 E. 用户订单

| ID | 接口 / 方法 | 前置条件 | 请求数据 | 预期响应 | 数据库预期变化 | 清理要求 | 风险 |
|---|---|---|---|---|---|---|---|
| E1 | `GET /api/orders/my` | USER token，已有订单 | `page=1,size=10,status=PENDING` | 200；只返回当前用户订单；过滤和分页正确 | 无写入 | 无 | 中 |
| E2 | `GET /api/orders/{id}` | USER token 查看自己订单 | path id | 200；`OrderDetailResponse`，items 快照金额/名称不随主数据变化 | 无写入 | 无 | 高 |
| E3 | `GET /api/orders/{id}` | USER A 访问 USER B 订单 | USER A token + B 的 order id | 403 | 无写入 | 无 | 高 |
| E4 | `PUT /api/orders/complete/{id}`、`PUT /api/orders/cancel/{id}`、`PUT /api/admin/orders/approve/{id}` | 分别使用非法状态订单 | path id | 全部 409；状态规则拒绝 | 无写入 | 无 | 高 |
| E5 | 状态流组合复用 B3/B7/B8/B6 | 记录每个订单 ID | 无新请求 | `PENDING -> PAID -> RENTING -> COMPLETED`；`PENDING -> CANCELLED`；逾期路径 `RENTING -> OVERDUE -> COMPLETED` | 每次变化有 order.updated_at 更新，schedule 状态同步 | 保留 | 高 |

### 8.9 F. 管理后台

| ID | 接口 / 方法 | 前置条件 | 请求数据 | 预期响应 | 数据库预期变化 | 清理要求 | 风险 |
|---|---|---|---|---|---|---|---|
| F1 | `POST /api/admin/equipment` | ADMIN token、分类已建 | `EquipmentCreateRequest`：categoryId、name、brand、model、description、dailyPrice、deposit、stock、status | 200；返回 Equipment | `equipment` +1，stock=available_stock，images=`[]` | 保留 | 中 |
| F2 | `PUT /api/admin/equipment/{id}` | ADMIN token，F1 器材 | 更新 name/brand/model/description/price/deposit/category/status | 200；不改变 stock | equipment 基础字段更新，stock/available_stock 不变 | 保留 | 中 |
| F3 | `PUT /api/admin/equipment/{id}/stock` | ADMIN token；先记录占用峰值 | `{stock:<newStock>}` | 新值不低于峰值返回 200；低于峰值返回 409 | 成功时 stock 与 available_stock 同步；失败无变化 | 保留 | 高 |
| F4 | `PUT /api/admin/equipment/status/{id}` | ADMIN token | query `status=OFF_SALE` | 200 | equipment.status 变更；下架后公共列表不可见 | 保留 | 中 |
| F5 | `POST /api/admin/categories` | ADMIN token | `{name:"phase63_cat",icon:"",sort:1}` | 200；返回 Category | `category` +1 | 保留 | 低 |
| F6 | `PUT /api/admin/categories/{id}` | ADMIN token | `{name:"phase63_cat_updated",icon,sort}` | 200 | category 字段更新 | 保留 | 低 |
| F7 | `DELETE /api/admin/categories/{id}` | 先测未引用分类，再测被器材引用分类 | path id | 未引用 200；被引用 409 | 未引用删除；被引用保留且器材不变 | 保留 | 中 |
| F8 | `GET/POST/PUT/DELETE /api/admin/photographers...` | ADMIN token | list page/size/keyword；body name、avatar、description、dailyPrice、deposit、status | list/create/update/delete 均成功；有活动档期时 delete 409 | photographer 插入/更新/逻辑删除；schedule 未完成时拒绝删除 | 保留；删除使用未引用测试行 | 中 |
| F9 | `GET/POST/PUT/DELETE /api/admin/makeup-artists...` | ADMIN token | 同 F8，资源类型独立 | 同 F8 | makeup_artist 插入/更新/逻辑删除；活动档期拒绝删除 | 保留；删除使用未引用测试行 | 中 |
| F10 | `GET /api/admin/orders/list`、`GET /api/admin/orders/{id}`、approve/reject | 已有用户订单；ADMIN token | list page/size/status；path id | 200；admin detail 包含 user 摘要、paymentStatus、returnStatus、items 快照 | approve/reject 只改变目标订单和档期 | 保留 | 高 |
| F11 | `POST /api/admin/maintenance/create` | ADMIN token、器材存在 | `{equipmentId,type:"REPAIR",description:"phase63",cost:10}` | 200；status=PENDING；created_by 为管理员 ID | `maintenance_record` +1 | 保留 | 中 |
| F12 | `PUT /api/admin/maintenance/status/{id}` | PENDING 记录 | query `status=IN_PROGRESS`；再 `status=COMPLETED` | 两次 200；非法跳转 400 | status 按允许迁移变化 | 保留 | 中 |
| F13 | `GET /api/admin/dashboard` | 测试数据已存在 | 无 | 200；统计值与只读 count 一致 | 无写入 | 无 | 中 |
| F14 | `GET /api/admin/charts` | 已有 COMPLETED 订单 | 无 | 200；`revenueTrend`、`revenueTrendScope`、`hotEquipment`、`orderStatus` | 无写入 | 无 | 中 |
| F15 | `POST /api/upload` | ADMIN token、F1 器材 | multipart `file`（真实小型 PNG）+ `equipmentId` | 200；返回 `/uploads/<uuid>.png` | `equipment_image` +1；`equipment.images` JSON 首位更新；专用上传目录新增文件 | 文件与库保留，终审后批准清理 | 中 |
| F16 | `POST /api/upload` | 管理员与普通用户分别请求；另用假图片内容 | multipart file + equipmentId | 普通用户 403；扩展名/文件头不匹配 400；equipmentId 不存在 404 | 无数据库变化；失败文件被补偿删除 | 无 | 高 |

## 9. 风险与操作限制

| 风险 | 等级 | 当前证据 | 操作限制 |
|---|---|---|---|
| 8080 已有本项目 Java 进程，数据库目标未知 | 高 | PID 7840、classpath 指向本项目、默认 profile 是 dev、当前 shell 无 DB 覆盖变量 | 禁止复用或自动停止；必须人工确认启动参数与数据库目标后再决定停止或保留 |
| 5173 已有本项目 Vite 进程 | 高 | PID 3224、命令行指向本项目 | 禁止复用；真实联调必须使用干净端口/进程 |
| 可能连接业务库 | 高 | active Java 进程目标未知；3306 有 13 个 established 连接 | 未确认专用库前不执行任何 Phase 6.3 写入 |
| 3306 多连接归属未知 | 中 | 端口检查显示 13 个 established | 只做专用库连接，不把端口在线当作权限或目标确认 |
| 环境变量未设置 | 中 | 当前 shell 所有数据库/测试变量不存在 | Phase 6.3.2 前必须在隔离进程作用域显式设置 |
| dev 本地默认值 | 中 | application-dev 存在字面默认；prod validator 会拒收 | 真实联调不得依赖默认值；报告不输出值 |
| Playwright `reuseExistingServer:true` | 中 | `frontend/playwright.config.js` | 现有 5173 服务不影响 4173，但后续仍应确认 4173 空闲；不得把已有页面状态当作新测试状态 |
| 人员/维保部分入参直接绑定 entity | 中 | AdminPhotographerController、AdminMakeupArtistController、MaintenanceRecordController | 真实联调必须增加非法值用例，不因前端校验存在而跳过 |
| 图片上传文件与数据库关联非跨资源事务 | 中 | FileUploadController、FileUploadService | 使用独立上传目录；失败用例后检查孤儿文件 |
| Git 工作区高度污染 | 中 | 108 个 status 条目、192 个 untracked 文件 | 不清理不提交；每阶段前后采集快照 |

## 10. 是否具备进入 Phase 6.3.1 的条件

结论：**有条件具备进入 Phase 6.3.1 文档化/测试资产固化阶段；尚不具备进入 Phase 6.3.2 真实 API 联调的条件。**

已满足：

1. 15 个必读文件存在并已读取。
2. Git 基线与上一轮报告后状态完全一致，未发生漂移。
3. 数据库配置、Flyway 边界、CI 隔离和集成测试保护逻辑已复核。
4. E2E 数量差异已更正：当前确实有 11 个顶层用例，历史 11/11 不再构成数量差异。
5. 已提出专用数据库命名、初始化、追踪和清理方案。
6. 已制定覆盖认证、器材、摄影师、化妆师、用户订单和管理后台的真实联调测试方案。

进入下一阶段前必须人工确认：

1. 当前 8080 进程、5173 进程和 3306 连接的归属与处置方式。
2. 是否批准创建 `photography_rental_phase6_test_20261210_01`。
3. 测试库凭据来源，以及 `JWT_SECRET`、`UPLOAD_DIR` 的隔离值。
4. 真实 API 测试的独立 spec/配置文件是否允许在后续阶段新增。
5. 失败或终审后的数据库/上传目录清理是否由人工单独批准。

本轮到此停止，不开始 Phase 6.3.1 执行，不启动服务，不连接数据库，不修改代码。

## 附录：证据命令

| 结论 | 命令 / 读取方式 |
|---|---|
| Git 状态 | `git status --porcelain=v1 --branch`；`git rev-parse HEAD`；`git ls-files --others --exclude-standard` |
| 必读文件 | `Test-Path`、`Get-Item`、`Get-Content` |
| 配置 | `Get-Content backend/src/main/resources/application*.yml`，secret/password 输出脱敏 |
| Flyway/依赖 | `Select-String backend/pom.xml`；`rg "spring\\.flyway|flyway.enabled|Flyway"` |
| CI | `Get-Content .github/workflows/ci.yml`，服务凭据输出脱敏 |
| 环境变量 | PowerShell `[Environment]::GetEnvironmentVariable(name,'Process')`，只输出存在/非空 boolean |
| Git 忽略 | `git check-ignore -v -- .env .env.local .env.production` |
| 测试资产 | `Get-ChildItem frontend/e2e`；`rg "^\\s*test\\(" frontend/e2e/phase5.spec.js`；`rg "@EnabledIfEnvironmentVariable" backend/src/test/java` |
| 端口/进程 | `Get-NetTCPConnection -LocalPort 8080,5173,3306,6379 -State Listen`；`Get-Process`；`Get-CimInstance Win32_Process` |
| 交付名可用 | `Test-Path PHASE_6_3_0_ENVIRONMENT_READINESS_RECHECK.md` 在写入前返回 False |
