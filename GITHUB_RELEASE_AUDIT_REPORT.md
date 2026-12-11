# GitHub 发布前全面技术审计报告（Phase A）

> 审计性质：**只读审计**。本阶段未修改、未删除任何现有项目文件；唯一新增文件为本报告。
> 审计范围：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental` 全部目录、Git 工作区与 Git 历史。
> 报告日期：2026-12-11
> 结论摘要：项目工程质量整体较高（分层清晰、安全实现扎实、CI 完整、文档充分），但**尚未达到公开发布条件**。存在 1 个 P0 安全问题（Git 历史与远程仓库中的硬编码 JWT 密钥）和 2 个 P1 发布阻断问题（大量成果未入库、运行时必需图片未版本化）。

---

## 1. 项目整体情况

| 指标 | 数值 | 说明 |
|---|---:|---|
| 项目文件总数（不含 .git/node_modules/target/dist） | 936 | 实测 |
| 项目体积（同口径） | 133.8 MB | 实测 |
| Java 文件 | 101 | main 78 + test 23 |
| Vue 文件 | 25 | App + 组件 + 页面 + 管理页 |
| Markdown 文档 | 28 | 根目录 18 + docs 6 + frontend 2 + 其他 |
| 图片资源 | 685 个 / 132.2 MB | PNG 356(84.9MB) + WebP 313(35.3MB) + JPG 16(12.0MB) |
| npm 直接依赖 | 12 | dependencies 8 + devDependencies 4 |
| Maven 直接依赖 | 11 | 另有 flyway-mysql 插件依赖 |
| Git 已跟踪文件 | 87 | 实测 `git ls-files` |
| Git 未跟踪文件（含目录展开） | 755 | `git status --porcelain -uall` |
| Git 已修改未提交 | 51 | 核心源码与配置（精确计数，初版报告误记为 39） |
| 后端测试（最近一次全量运行产物） | 116 用例：0 失败 / 0 错误 / 14 跳过 | `backend/target/surefire-reports` 汇总 |

技术栈：Spring Boot 3.2.5 + Java 17 + MyBatis-Plus + MySQL + Spring Security(JWT) + Flyway(Maven 插件)；Vue 3 + Vite + Element Plus + Pinia + ECharts + Playwright。

---

## 2. 当前 Git 状态

```text
branch:    main
HEAD:      5a82eee "unversioned files push"
remote:    origin = https://github.com/Pessimist18/Photography_Rental.git
sync:      main 领先 origin/main 2 个提交（39fe09a、5a82eee 未推送），落后 0
modified:  51 个已跟踪文件未提交（含全部核心 Controller/Service、pom.xml、ci.yml、README）
untracked: 755 个文件（含人员模块后端代码、application-dev/prod.yml、db/ 迁移、
           前端组件/样式/e2e、docs/、scripts/、全部阶段报告、图片资产清单）
.git 体积: 0.2 MB；历史中无大文件、无 LFS 对象、仅 favicon.svg 一个图片被跟踪
```

**风险评估**：当前工作区承载了多个阶段的核心成果（人员模块、资源预约、CI、数据库迁移、前端组件体系）。任何 `git clean` 类操作都会造成不可恢复的损失。禁止任何清理类 Git 命令；后续必须按提交计划逐组入库（见第 16/20 节）。

---

## 3. 项目目录结构分析

### 3.1 合理的目录

- `backend/src/main/java/com/photography/rental/{common,config,controller,dto,entity,mapper,service}`：分层清晰，命名一致。
- `backend/src/main/resources/db/{schema,seed,demo,checks}`：职责划分明确（正式结构 / 种子 / 可选演示 / 运维检查）。
- `frontend/src/{api,components,directives,router,store,styles,utils,views}`：结构规范，路由全部懒加载。
- `frontend/e2e`、`backend/src/test`：测试资产完整。
- `docs/`：含正式迁移指南与开发基线。

### 3.2 可疑 / 臃肿目录（逐项判断）

| 目录 | 规模 | 性质 | 处理建议 |
|---|---|---|---|
| `frontend/visual-audit/` | 85.2 MB（262 个 PNG，70.8 MB） | 历史 UI 视觉审计截图（6.1-6.4 各阶段） | **移出仓库归档**，不随发布提交（P2，F-10） |
| `frontend/tmp-imagegen/` | 13.1 MB（14 个文件） | 图片生成临时工作目录，含 Wikimedia Commons/Openverse/Unsplash 原始素材 | 本地归档保留，不提交；CC BY-SA 4.0 素材署名信息已记录在 `frontend/IMAGE_MANIFEST.md`（P2，F-11） |
| `uploads/` | 19.8 MB（129 文件） | 后端静态资源根：顶层 78 WebP + `white/` 48 WebP + `_backup/` | `white/` 必须保留且建议入库（见 F-03）；顶层 78 个疑似被数据库引用，默认保留待确认；`_backup/` 归档候选 |
| `backend/uploads/_backup/` | 2.1 MB（27 文件，含 rollback.json/sql） | 2026-12-10 图片替换回滚备份 | 历史资产：本地归档，不随发布提交（P2，F-13） |
| `frontend/debug-*.png` | 630 KB（4 文件） | 调试截图 | 删除候选（P2，F-12） |
| `frontend/test-results/` | 1 文件 | Playwright 运行产物 | 已被 .gitignore 忽略，无需处理 |
| `backend/target/`、`frontend/dist/`、`frontend/node_modules/` | - | 构建/依赖产物 | 均已正确忽略，保留本地 |
| `.idea/`、`backend/.idea/`、`frontend/.vscode/` | - | IDE 配置 | 已正确忽略，保留本地 |

---

## 4. 后端代码质量分析

### 4.1 总体评价：良好

- **分层与职责**：Controller 均为薄层；业务集中在 Service；`OrderService` 实现了幂等创建、资源行锁（`lockResources`）、时间校验、事务回滚，设计成熟。
- **安全实现扎实**：`FileStorageService` 具备扩展名白名单 + 文件头魔数校验（`ImageUploadValidator`）+ UUID 文件名 + 路径穿越防护 + 原子写入 + 根目录约束删除；`ProductionConfigurationValidator` 在生产 profile 下拒绝开发默认值（DB 密码/JWT Secret），属于优秀的防呆设计。
- **异常体系**：`GlobalExceptionHandler` + `BusinessException` + `Result` 统一封装；未发现吞噬异常或 `printStackTrace`。
- **代码卫生**：全源码扫描 `System.out.print|printStackTrace|TODO|FIXME|XXX|console.log` **零命中**；`!important` 仅 5 处（其中 4 处为无障碍 reduced-motion 标准写法）。
- **事务边界**：`createOrder` 等 `@Transactional(rollbackFor = Exception.class)` 标注正确；订单状态刷新采用逐单 `selectByIdForUpdate` 串行推进，属有意设计（行锁安全），非性能缺陷（P3 观察项 F-21）。

### 4.2 发现的问题

| 编号 | 级别 | 位置 | 问题 | 建议 |
|---|---|---|---|---|
| F-06 | P2 | `pom.xml`、`config/RedisConfig.java` | `spring-boot-starter-data-redis` 与 `RedisTemplate` Bean 全项目**无任何业务引用**（仅配置类自身定义） | 确认后移除依赖与配置类，或补充真实用途文档 |
| F-16 | P2 | `frontend/src/components/SectionHeader.vue` | 组件零引用（8 个公共组件中唯一未使用者） | 删除候选，删除前执行构建回归 |
| F-21 | P3 | `service/OrderService.java:139-151,246-274` | 逐项创建档期 / 逐单行锁刷新，存在循环内单条 SQL | 属并发安全的有意设计；若订单量大可评估批量优化，当前不建议改动 |

未发现：重复工具类、空方法、死代码、循环依赖、Controller 直连 Mapper、缺失分页的全表查询。

---

## 5. 前端代码质量分析

### 5.1 总体评价：良好

- 路由全部懒加载，守卫实现 `requiresAuth` / `requiresAdmin` 双层校验（frontend/src/router/index.js）。
- API 层统一封装：请求拦截注入 Bearer Token，响应拦截统一错误提示、401 过期处理（`auth-expired` 事件 + store 登出），登录请求防循环跳转逻辑正确。
- 视觉成果保护确认：首页/商城/摄影师/化妆师/订单/管理后台布局与交互未被本报告建议触碰。
- `frontend/scripts/` 8 个视觉审计/图像处理脚本为开发期工具（package.json 未引用，手动执行），与 `IMAGE_MANIFEST.md` 配套。

### 5.2 发现的问题

| 编号 | 级别 | 位置 | 问题 | 建议 |
|---|---|---|---|---|
| F-07 | P2 | `frontend/src/assets/images/equipment/`（78 文件，2.6 MB）、`frontend/src/assets/images/defaults/`（10 文件，1.1 MB） | **源码零引用**：`assets/images/index.js` 的 glob 仅含 `home/`、`misc/`、`personnel/`；无任何动态导入命中这两个目录 | 确认为旧兜底方案遗留后删除或归档；删除前跑构建 + 关键页面视觉回归 |
| F-09 | P2 | `home--service--makeup*`、`home--work--04*`、`personnel--default--makeup-work*` | 同一张图的 3 份拷贝 x 4 个尺寸 = 12 个文件字节级完全相同（SHA-256 实测） | 其中 2 个槽位被引用、1 个属未引用 defaults 组；Phase B 统一处理 |
| F-19 | P3 | `frontend/index.html:17` | `apple-touch-icon` 指向 244 KB 的 `brand--share--01.webp`，偏大且格式非传统 PNG | 可生成轻量 PNG 图标（非阻断） |
| F-18 | P3 | `frontend/index.html:20-24` | Google Fonts CDN 外链：离线/内网环境字体降级，国内访问不稳定 | 可选：自托管字体子集（非阻断） |

---

## 6. Maven 依赖分析

| 依赖 | 版本 | 使用情况 | 结论 |
|---|---|---|---|
| spring-boot-starter-web/security/validation/test | BOM 3.2.5 | 全部使用 | 保留 |
| mysql-connector-j (runtime) | 8.3.0 | 使用 | 保留 |
| mybatis-plus-spring-boot3-starter | 3.5.5 | 使用 | 保留 |
| jjwt-api/impl/jackson | 0.12.3 | 使用 | 保留 |
| lombok (optional) | BOM | 使用，且打包排除 | 保留 |
| **spring-boot-starter-data-redis** | BOM | **无业务引用** | 移除候选（F-06） |
| flyway-maven-plugin + flyway-mysql | 13.13.0 | 迁移执行入口 | 保留 |

- 无重复依赖、无版本冲突、无多余 profile；依赖范围（runtime/test/optional）标注正确。
- 注意：Spring 侧未引 flyway-core 自动装配，迁移统一走 `mvn flyway:migrate`，与 `docs/DATABASE_MIGRATION_GUIDE.md` 一致，属有意设计。
- Maven Wrapper 实际不存在（`backend/.mvn/` 为空目录，无 mvnw 脚本），但 .gitignore 存在 wrapper 相关规则（F-20，P3：二选一，删除残留规则或补齐 wrapper）。

---

## 7. npm 依赖分析

| 依赖 | 版本 | 类别 | 结论 |
|---|---|---|---|
| vue / vue-router / pinia | 3.5.40 / 5.2.0 / 4.0.3 | prod | 使用中 |
| element-plus + icons | 2.14.4 / 2.3.2 | prod | 使用中 |
| axios | 1.19.0 | prod | 使用中；**存在高危 advisory**（F-05） |
| echarts + vue-echarts | 6.1.0 / 8.1.0 | prod | 使用中（Charts 页） |
| vite + plugin-vue | 8.2.1 / 6.0.8 | dev | 使用中 |
| @playwright/test | 1.65.2 | dev | 使用中（e2e） |
| sharp | 0.35.6 | dev | 使用中（图像处理脚本） |

**F-05（P2）**：`npm audit` 报告 **6 个 high、0 critical**，全部可通过 `npm audit fix` 无破坏修复：

- `vue`/`@vue/server-renderer` < 3.5.42：XSS（GHSA-g2v6-rqmx-r4w6）。**生产依赖**；本项目为纯 SPA 无 SSR，实际可利用路径低，但仍建议升级。
- `axios` 1.0.0-1.19.0：12 条 advisory（原型污染/ReDoS/头注入/SSRF 边缘等）。**生产依赖**，浏览器端 fetch 适配器为主要使用路径，实际暴露有限。
- `follow-redirects`、`source-map-js`：传递依赖，构建/请求链路。

推荐最小方案：仅执行 `npm audit fix`（axios 与 vue 获得补丁版本），不批量升级其他依赖；修复后跑 `npm ci && npm test && npm run build && npm run test:e2e`。

---

## 8. SQL 和数据库分析

| 文件 | 用途 | 结论 |
|---|---|---|
| `db/schema/V1__initial_schema.sql` | 初始建表（11 张表，utf8mb4，含外键/索引） | 正式结构，保留 |
| `db/schema/V2__resource_booking.sql` | 资源预约升级（多态资源、软删等），文件头注明由 20261208 原件派生 | 正式结构，保留 |
| `db/schema/V3__personnel_soft_delete.sql` | 人员软删除 | 正式结构，保留 |
| `db/seed/20261208_personnel_seed.sql` | 旧演示种子，文件头明确标注 "DO NOT EXECUTE - audit history" | 历史记录，保留 |
| `db/demo/V100__personnel_demo_seed.sql` | 可选英文演示种子，刻意置于 Flyway 默认路径之外 | 设计合理，保留 |
| `db/checks/existing_v2_preflight.sql` | 存量库接入 Flyway 基线前的只读检查 | 运维工具，保留 |
| `db/migration/20261208_resource_booking.sql` | V2 的原始非版本化副本（内容重复，仅注释差异） | **F-15（P2）**：重复文件；建议归档至 `docs/history/` 或文件头补充说明，不删除 |

- 实体/表结构一致性：抽查 `Equipment`/`Order`/`OrderItem`/`Photographer` 等实体与 schema 字段一致（含 `deleted` 逻辑删除、多态 `resource_type/resource_id`）。
- Flyway 插件仅指向 `db/schema`，demo/check 目录不会被误执行，配置正确。
- CI 中使用隔离 schema（phase2-5 独立库）验证迁移可重复执行，策略安全。
- 本阶段**未连接、未执行任何数据库操作**（遵守数据库保护规则）。

---

## 9. 图片和静态资源分析

### 9.1 总量分布

| 位置 | 数量 | 体积 | 引用状态 |
|---|---:|---:|---|
| `frontend/visual-audit/` | 262 PNG | 70.8 MB | 无代码引用（历史 QA 截图） |
| `frontend/tmp-imagegen/` | 14 | 13.1 MB | 无代码引用（生成素材源） |
| `frontend/src/assets/images/` | 150 WebP | 11.4 MB | home/misc/personnel 62 个被 glob 引用；**equipment 78 个与 defaults 10 个零引用**（F-07） |
| `uploads/`（顶层） | 78 WebP | 约 15 MB | 疑似被数据库 `equipment.images` URL 引用（`/uploads/equipment--*` 模式，`equipmentImages.js` 有专门重写正则）；**默认保留，待数据库确认** |
| `uploads/white/` | 48 WebP | 约 4 MB | **被前端硬编码 URL 引用**（`/uploads/white/equipment--*`，见 `assets/images/index.js:39-44`、`utils/equipmentImages.js:13,25`）为运行时必需 |
| `uploads/_backup/`、`backend/uploads/_backup/` | 29 | 约 2.3 MB | 无引用（回滚备份） |
| `frontend/public/`（og/brand/favicon） | 3 | 约 300 KB | index.html 引用 |
| `frontend/debug-*.png` | 4 | 630 KB | 无引用 |

### 9.2 关键结论

1. **uploads 顶层 78 个 WebP 与 `frontend/src/assets/images/equipment/` 的 78 个文件 100% 字节级相同**（SHA-256 全量比对实测）。frontend 侧零引用，uploads 侧可能被数据库引用，因此保留 uploads 侧、frontend 侧列入删除候选（F-08）。
2. **无不合理格式转换**；全部最终图已是 WebP 且多尺寸（480/960/1600），命名规范统一（`<域>--<id>--<slug>-<宽>.webp`），质量良好。
3. 原始素材许可已在 `frontend/IMAGE_MANIFEST.md` 逐槽位记录（CC0 / CC BY-SA 4.0 / Unsplash / 本地素材）。**CC BY-SA 4.0（Wikimedia Commons，Dmitry Makeev 两张）发布时必须在 README 或 CREDITS 中保留署名**（P2 发布材料项，Phase D 处理）。
4. 未发现失效占位图、错误命名、SVG 冗余（仅 favicon.svg，被引用）。

---

## 10. 安全风险分析

### 10.1 **P0：Git 历史与远程仓库中的硬编码 JWT 签名密钥（F-01）**

**证据**（本报告只脱敏引用，不完整复述密钥）：

```text
$ git show origin/main:backend/src/main/resources/application.yml
    secret: [REDACTED: legacy JWT secret fragment]（静态字符串，完整值已在远程历史中，必须轮换作废）

$ git log --all -S '[REDACTED: legacy JWT secret fragment]'
98d7694 / efc05e2 Initial commit（引入）
39fe09a 器材租赁 + 摄影师/化妆师档期预约（移除，该提交尚未推送）
```

**风险**：远程 `origin/main` 是该仓库在 GitHub 上的当前公开内容，**签名密钥已经公开**。任何持有该值的人可对仍使用此密钥的环境签发任意用户（含 ADMIN）的有效 JWT。

**必须的处置（需您确认后执行）**：
1. **凭据轮换（必做）**：所有真实环境改用新的随机至少 32 字节 `JWT_SECRET` 并视为旧值永久作废；本地未推送提交已把源码改为 `${JWT_SECRET}` 注入，方向正确。
2. **历史清洗（可选但推荐）**：使用 `git filter-repo` 从全部历史中移除该字符串后强推（需您明确授权，且会让已克隆副本与远程分叉）。
3. **验证**：轮换后旧 Token 全部失效；`ProductionConfigurationValidator` 已能拒绝开发默认值，生产启动被 env 约束。

### 10.2 其他安全检查结果

| 检查项 | 结果 |
|---|---|
| 工作区配置敏感信息 | 干净。全部走 `${ENV:default}`，dev 默认值（DB 123456、local-dev-only secret）明确标注本地专用，生产 validator 强制拒绝 |
| 硬编码密钥扫描（源码） | 零命中 |
| 私人信息 | `PHASE_*` 报告含本地路径（`C:/Users/Q/...`），公开时无实质风险但建议留意 |
| 用户真实上传 | `uploads/` 为开发演示素材（设备/棚拍图），无个人人脸隐私内容；`_backup` 内含测试回滚 SQL，无敏感数据 |
| 日志/Token 泄露 | 未发现日志文件入库；`test-results/` 仅 `.last-run.json` |
| 依赖漏洞 | npm 6 high（见 F-05）；Maven 侧未发现已知高危（Spring Boot 3.2.5 为 2024 补丁线，可选升级 3.2.x 最新补丁） |
| CORS | `allowed-origin-patterns` 环境变量控制，默认仅本地开发源；`allowCredentials(true)` 与 patterns 配合可接受 |
| Token 存储 | localStorage（P3 观察项 F-22）：演示项目常规做法，XSS 面由 Vue 默认转义覆盖；若生产化建议 HttpOnly Cookie |

---

## 11. Git 管理分析

### 11.1 做得好的

- `.git` 仅 0.2 MB，无大文件、无 LFS 依赖、无 node_modules/target/dist/IDE 文件被跟踪。
- 三层 .gitignore（根/backend/frontend）覆盖合理。
- 提交历史 8 个，信息语义清晰（功能维度命名）。

### 11.2 问题

| 编号 | 级别 | 问题 | 建议 |
|---|---|---|---|
| F-02 | P1 | 755 个未跟踪文件 + 39 个已修改文件未提交；本地领先远程 2 个提交。核心成果（人员模块、db/ 迁移、dev/prod 配置、前端组件体系、e2e、docs、CI 修改）**均不在版本控制内** | Phase C 回归通过后，按第 16 节提交组计划逐组 `git add <明确路径>` 入库并推送；严禁 `git add .` |
| F-03 | P1 | `uploads/white/`（48 个 WebP）被前端硬编码引用，但根 `.gitignore` 的 `uploads/*` 把它排除且从未入库；`uploads/.gitkeep` 也未被跟踪，**全新克隆后所有器材图 404** | 二选一：(a) `.gitignore` 增加白名单 `!uploads/white/`（演示资产入库，约 4 MB）；(b) 前端改为打包引用 bundled 资源。**需您决策**；顶层 78 个若确认被 DB 引用则同样需要入库或改 seed |
| F-14 | P2 | 根目录 18 份 `PHASE_*` / `PROJECT_ANALYSIS_REPORT` / 图片清单 md（约 330 KB）暴露在根目录 | 历史有价值：移入 `docs/history/`，正式对外文档仅留 README + docs 指南 |
| F-20 | P3 | Maven wrapper 规则存在但 wrapper 不存在 | 删除空 `backend/.mvn/` 与无用 ignore 规则，或补齐 wrapper（CI 用 setup-java 的 mvn，不受影响） |

---

## 12. 文档分析

| 文档 | 分类 | 状态 | 建议 |
|---|---|---|---|
| `README.md`（根，509 行重写过） | 对外正式 | 内容与当前架构一致：技术栈/业务规则/数据模型/API/环境变量/运行/测试/部署/已知限制齐全 | 保留；发布前补充：图片素材署名（CC BY-SA）、License 声明、JWT 密钥轮换说明 |
| `docs/DATABASE_MIGRATION_GUIDE.md` | 对外/运维正式 | 内容完整（安全原则/执行顺序/新环境/存量接入/备份恢复） | 保留 |
| `docs/DEVELOPMENT_BASELINE.md`（52 KB） | 开发历史 | 开发前基线快照，含风险清单 | 保留，移入 `docs/history/` |
| `docs/PHASE_1~4_CHANGELOG.md` | 开发历史 | 各阶段变更与验证记录，有价值 | 保留，移入 `docs/history/` |
| 根目录 18 份 `PHASE_6*` / 图片清单 / `PROJECT_ANALYSIS_REPORT.md` | 混合 | 部分与 docs 内容重叠，但含最新阶段细节 | 保留价值，移入 `docs/history/`（F-14） |
| `frontend/README.md` | 对外正式 | 最新、准确（开发/路由/构建） | 保留 |
| `frontend/IMAGE_MANIFEST.md` | 正式资产清单 | 槽位/比例/alt/来源/许可齐全 | 保留（发布素材） |

未发现内容矛盾、失效链接或错误路径。

---

## 13. 测试情况

| 层级 | 内容 | 最近结果 | 本阶段状态 |
|---|---|---|---|
| 后端单元/集成（本地产物） | 23 个测试类 | 116 用例：0 失败 / 0 错误 / 14 跳过（DB 集成在无 DB 环境变量时按设计跳过） | 引用已有产物，未重新执行 |
| 数据库迁移集成 | `DatabaseMigrationIntegrationTest` 等，CI 使用 4 个隔离 schema 验证可重复迁移 | CI 工作流已定义 | 本地未执行（只读阶段） |
| 前端单元 | `node --test`：`requestError.test.js`、`orderRules.test.js` | CI 已定义 | 未重新执行 |
| 浏览器 E2E | Playwright 2 个 spec（equipment、phase5） | CI 已定义 | **Mock API 测试**（page.route 拦截，spec 源码证实），**不是真实前后端联调**，报告如实区分 |
| 真实数据库联调 | - | - | 未执行（遵守数据库保护规则） |

---

## 14. 构建情况

- 本阶段为只读审计，**未执行新的 Maven/npm 构建与启动**。
- 现有产物证据：`backend/target/surefire-reports`（48 份报告）与 `frontend/dist/`（113 个资产文件）表明两端最近构建/测试成功。
- CI 定义（`.github/workflows/ci.yml`，本地有未提交修改）：backend test -> MySQL 集成 -> frontend test+build+Playwright，链条完整。

---

## 15. 项目发布风险

| 级别 | 风险 | 阻断发布？ |
|---|---|---|
| P0 | JWT 密钥已在公开远程历史中（F-01） | **是**：必须完成轮换决策与处置 |
| P1 | 755 未跟踪 + 39 未提交的成果丢失/发布不完整风险（F-02） | **是**：不入库则发布的是残缺仓库 |
| P1 | 全新克隆图片资源 404（F-03） | **是**：克隆即跑的体验损坏 |
| P2 | npm 6 个高危（可最小修复，F-05）；未使用依赖/资产/组件（F-06/07/08/16）；体积治理（F-10/11/12/13）；文档归位（F-14）；SQL 副本（F-15）；素材署名（见 9.2） | 否（合并到 Phase B 批次） |
| P3 | 字体 CDN、图标体积、wrapper 残留、观察项 | 否 |

**发布结论：暂不满足公开条件。** 完成 P0 处置 + P1 两项后，项目具备发布条件的把握很高（代码质量、测试、文档、CI 均已到位）。

---

## 16. 优化建议（Phase B 整改计划，待您授权）

按优先级排序，每批独立验证：

1. **B-P0 批次（仅决策+Git 操作）**：确认 JWT 密钥已轮换策略 -> 选择是否历史清洗 -> 推送含修复的本地提交（39fe09a 已移除源码中的密钥）。
2. **B-P1 批次**：`.gitignore` 白名单 `uploads/white/` 与 `uploads/.gitkeep`（或改前端引用策略，二选一）；随后按提交组入库：
   - G1 配置与 CI：`.gitignore`、`ci.yml`、`application-dev/prod.yml`、`pom.xml`
   - G2 后端：人员/预约模块全部新 Java 文件 + 修改文件
   - G3 前端：组件/样式/工具/视图修改 + `index.html` + package 锁文件
   - G4 数据库：`backend/src/main/resources/db/`
   - G5 测试：backend/src/test 新增 + frontend e2e + 单测
   - G6 文档：README、docs/、阶段报告归档移动
   - G7 静态资产：`uploads/white/`、`frontend/src/assets/images/`（引用部分）、`public/`
3. **B-P2 批次**：`npm audit fix`；移除 Redis 依赖与配置类；删除未引用前端资产（equipment/defaults）与 `SectionHeader.vue`；删除 debug PNG；visual-audit/tmp-imagegen/备份目录移出仓库归档；根报告移 `docs/history/`；`db/migration` 原件归档。
4. **B-P3 批次（可选）**：字体自托管、图标优化、wrapper 清理。
5. 每批完成后执行：`mvn -B clean test`、`npm ci && npm test && npm run build && npm run test:e2e`、关键页面人工视觉核对。

---

## 17. 建议删除 / 移出仓库清单（全部待您授权，逐项可复核）

| 路径 | 理由 | 处置 |
|---|---|---|
| `frontend/src/assets/images/equipment/`（78 文件，2.6 MB） | 源码零引用，且与 uploads 顶层 100% 重复 | 删除（构建+视觉回归后） |
| `frontend/src/assets/images/defaults/`（10 文件，1.1 MB） | 源码零引用 | 删除（同上） |
| `frontend/src/components/SectionHeader.vue` | 零引用组件 | 删除（构建验证） |
| `frontend/debug-*.png`（4 文件） | 调试截图 | 删除 |
| `spring-boot-starter-data-redis` + `RedisConfig.java` | 无业务引用 | 删除（启动验证） |
| `frontend/visual-audit/`（85.2 MB） | 历史 QA 截图 | **移出仓库本地归档**，不提交 |
| `frontend/tmp-imagegen/`（13.1 MB） | 临时素材源（许可信息已在清单） | 移出仓库本地归档 |
| `uploads/_backup/`、`backend/uploads/_backup/`（约 2.3 MB） | 回滚备份 | 移出仓库本地归档 |
| `db/migration/20261208_resource_booking.sql` | V2 的重复副本 | 归档至 `docs/history/`（不删除） |

**明确不删**：`uploads/` 顶层 78 WebP（疑似 DB 引用）、全部 SQL、`scripts/` 工具、全部阶段报告（归档保留）、`frontend/scripts/`（开发工具）、CC BY-SA 素材的成品图。

---

## 18. 建议保留清单（核心资产）

- 全部业务源码（含 755 个未跟踪文件——它们是项目主体）
- `backend/src/main/resources/db/` 全部 SQL（结构/种子/检查/迁移历史）
- `uploads/white/` 48 个运行时必需图片（并建议入库）
- `frontend/src/assets/images/{home,misc,personnel}`、`frontend/public/` 三件套
- `frontend/e2e/`、`backend/src/test/` 全部测试
- `docs/`、两份 README、`IMAGE_MANIFEST.md`
- `.github/workflows/ci.yml`、三层 .gitignore
- `scripts/` 与 `frontend/scripts/` 图像工具链（发布可选提交，至少本地保留）

---

## 19. 建议重构文件清单

本阶段**无必须重构项**。可选的低风险改进（P3，均非发布阻断）：

- `OrderService` 状态刷新/档期创建的批量化（仅当数据量成为真实瓶颈时）
- `frontend/src/store/user.js` 多字段 localStorage 读写可收敛为单一持久化对象（纯内部实现，不改行为）

---

## 20. 优化优先级总表

| 优先级 | 编号 | 事项 | 状态 |
|---|---|---|---|
| P0 | F-01 | JWT 密钥已在公开远程历史：轮换（必做）+ 历史清洗决策 + 推送修复提交 | 待您决策 |
| P1 | F-02 | 755 未跟踪 + 39 未提交成果按提交组入库并推送 | 待授权 |
| P1 | F-03 | `uploads/white/` 入库或前端改打包引用（含 `uploads/.gitkeep` 入库） | 待您选择方案 |
| P2 | F-05 | npm audit fix（axios/vue 最小升级） | 待授权 |
| P2 | F-06 | 移除未使用 Redis 依赖 | 待授权 |
| P2 | F-07 | 删除未引用前端资产 equipment/defaults | 待授权 |
| P2 | F-08 | uploads 顶层与 frontend equipment 重复的二选一治理（确认 DB 引用后） | 待确认 |
| P2 | F-09 | 同图 12 文件去重（与 F-07 合并处理） | 待授权 |
| P2 | F-10~13 | visual-audit / tmp-imagegen / debug png / 备份目录归档 | 待授权 |
| P2 | F-14 | 根目录报告移 docs/history/ | 待授权 |
| P2 | F-15 | db/migration 重复件归档 | 待授权 |
| P2 | F-16 | SectionHeader.vue 删除 | 待授权 |
| P2 | F-17 | LICENSE 未提供：建议 MIT 或 Apache-2.0；注意 CC BY-SA 4.0 素材需署名、Unsplash 许可条款 | 待您决策 |
| P3 | F-18/19 | 字体自托管、touch icon 优化 | 可选 |
| P3 | F-20 | Maven wrapper 残留清理 | 可选 |
| P3 | F-21/22 | 循环单条 SQL 观察、localStorage Token 观察 | 仅记录 |

---

## 附：本次审计执行的只读操作

`git status/log/show/rev-list/ls-files/check-ignore`、文件系统枚举与统计、SHA-256 比对、`rg` 全文扫描、`npm audit`/`npm ls`（只读查询）。未执行任何构建、测试、数据库连接或 Git 写操作。
