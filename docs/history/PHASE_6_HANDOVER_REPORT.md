# Phase 6 项目接管报告

> 交接日期：2026-12-10  
> 接管方式：只读检查。未修改代码、配置或数据库数据，未执行任何 Git 写操作。  
> 数据库操作：仅执行 SELECT 元数据查询和一次连接验证，未执行写入。  
> 当前阶段：Phase 6.3.0 已完成，等待人工验收；本报告不推进 Phase 6.3.1。

## 0. 结论摘要

1. 项目整体健康，可以进入 Phase 6.3.1，但必须先确认专用测试库、凭据来源和 Mock/真实测试隔离方案。
2. Phase 6.3.0 审计总体可信，但有一处需要修正：报告称 dev 默认数据库密码与实际凭据不一致，本轮实测该默认密码可以连接，失配结论不成立。该风险从“中”降为“环境差异，6.3.1 再确认”。
3. 当前 Git 工作区 106 条变更全部保留；本报告是本轮唯一新增文件，之后为 107 条。
4. 6.3.1 只写测试方案，不启动后端、不写数据库；真正连接数据库在 6.3.2。
5. Phase 6.2 已人工验收并冻结，除非发现明确缺陷，不回头修改。

## 1. 项目现状

### 1.1 项目定位

这是一个面向摄影器材租赁、摄影师预约和化妆师预约的前后端分离 Web 应用，同时用于毕业设计、个人作品集和求职展示。项目不是从零开始的练习项目，而是已经积累多个阶段成果的成熟度较高的工程。

### 1.2 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 17、Spring Boot 3.2.5、Spring Security + JWT、MyBatis-Plus 3.5.5、MySQL、Maven 3.8.1 |
| 前端 | Vue 3.5、Vite 8、Vue Router 5、Pinia 4、Axios 1.19、Element Plus 2.14、ECharts 6 |
| 测试 | JUnit 5 + Mockito、Node 内置测试、Playwright 1.65 |
| 迁移 | Flyway Maven 插件 13.13.0，脚本位于 `backend/src/main/resources/db/schema` |

### 1.3 核心业务线

1. 摄影器材租赁。
2. 摄影师预约。
3. 化妆师预约。

配套能力包括注册登录、个人信息、用户订单、订单详情、预约管理、器材与分类管理、摄影师与化妆师管理、维保管理、管理后台、数据统计图表、图片上传展示和角色权限控制。

### 1.4 当前运行状态

| 项目 | 状态 |
|---|---|
| MySQL | 运行中，3306 可连接，版本 9.6.0 |
| 后端 8080 | 未监听 |
| 前端 5173 | 未监听 |
| Redis 6379 | 未监听；审计结论为 Lettuce 懒连接，未启动不阻断后端 |
| Node / npm | v24.16.0 / 11.13.0 |
| Java / Maven | 17.0.12 / 3.8.1 |

### 1.5 代码规模快照

| 目录 | 文件数 |
|---|---|
| `frontend/src` | 36 |
| `backend/src/main/java` | 77 |
| `backend/src/test/java` | 23 |
| `backend/src/main/resources` | 10 |
| `docs` | 6 |
| `uploads` | 1 |

## 2. 已完成阶段

### 2.1 Phase 1 至 Phase 4

已完成核心业务、租赁与预约、订单状态流转、库存与预约并发处理、锁顺序与并发安全、过去时间预约校验、人员逻辑删除、收入口径、取消规则、数据库迁移及测试。

历史记录的测试结果：

| 检查项 | 历史结果 |
|---|---|
| 后端测试 | 68 通过，0 失败，0 错误，19 跳过 |
| Phase 4 数据库验证 | 13/13 |
| 前端单元测试 | 8/8 |
| 前端构建 | 成功 |

注意：以上是历史阶段结果，本轮未重新运行，不能当作当前工作区已复验的结论。

### 2.2 Phase 5

已完成生产配置安全、上传文件与数据库一致性处理、器材与分类 CRUD、前端 Playwright E2E、CI 配置、环境与数据库安全审计、提交前检查和历史修改保护。

历史限制：

- Playwright E2E 使用 API Mock。
- MySQL 8.0 GitHub Actions 曾完成配置，但没有真实 CI 运行记录，不能宣称 CI 已通过。
- 生产数据库迁移需要单独受控处理。
- 支付、退款、押金流水并非当前已完整实现的功能，不能宣称完成。

### 2.3 Phase 6.0：前端只读审计

审计报告为 `PHASE_6_FRONTEND_AUDIT.md`。仓库中没有单独命名为 `PHASE_6_0_*` 的文件，后续不要重复创建同义报告。

审计覆盖 18 条实际路由、16 个 Vue 视图、组件重复度、页面 API、未消费接口、Mock E2E 边界、UI/UX 问题和 技术风险。审计时前端还没有 `src/components/` 目录，页面以页内实现为主。

### 2.4 Phase 6.1：基础设计系统

已建立：

- `frontend/src/styles/tokens.css`：统一设计 tokens 和 Element Plus 变量映射。
- 响应式 AppShell：桌面主导航、管理后台入口、移动端 Drawer。
- `AppPage.vue`：统一页面容器、标题、工具栏和页脚插槽。
- `AsyncSection.vue`：统一加载、空、错误、成功四态和重试。
- 试点页面：Home、Equipment。

未建立独立 AdminLayout，原因是当前管理路由是 `Layout.vue` 下的平级子路由，直接重排会影响守卫、active link 和 E2E selector，留给 Phase 6.4。

历史验证：`npm test` 8/8、`npm run build` 成功、`npm run test:e2e` 11/11；30 张多视口截图。E2E 仍为 API Mock。

### 2.5 Phase 6.2：前端视觉大改

已人工验收通过并冻结。主要成果：

- 18 条实际路由全部纳入视觉矩阵。
- 旧深色页面改造：器材详情、摄影师详情、化妆师详情、用户订单详情、管理端订单详情、器材管理、分类管理、人员管理、订单管理、维保管理、数据图表。
- 新增共享组件：`ResourceImage`、`PriceDisplay`、`StatusTag`、`SectionHeader`。
- 新增管理端共享样式层：`frontend/src/styles/admin.css`。
- 清理旧主题的白字浅底、深蓝信息面板、旧蓝色和橙色强调色。
- 业务保护：路由、守卫、API、订单 payload、价格逻辑、E2E 断言、`admin` testid 均未改动。

历史验证：

| 检查项 | 结果 |
|---|---|
| `npm test` | 8/8 |
| `npm run build` | 成功，保留已知 ECharts 大 chunk warning |
| `npm run test:e2e` | 11/11 |
| 路由视觉覆盖 | 18/18 |
| 截图 | 70 张 |
| 机器横向溢出检查 | 0 |
| 人工视觉验收 | 全部通过 |

Phase 6.2 的 E2E 仍使用 API Mock，不能描述成真实后端联调。真实摄影素材、独立 AdminLayout、移动端订单卡片属于后续优化，不是 6.2 验收失败。

### 2.6 Phase 6.3.0：只读环境审计

审计报告为 `PHASE_6_3_0_ENVIRONMENT_AUDIT.md`。审计全程只读，交付物只有该报告；工作区从 105 条变为 106 条。

审计结论：

- 工具链完整：Node、npm、Java、Maven、MySQL 齐备。
- 后端 Spring Boot 3.2.5 + JWT + MyBatis-Plus 配置清晰，统一响应和全局异常处理完备。
- 前端 axios、Pinia、路由守卫、E2E Mock 配置完整。
- 前后端 API 静态对照匹配，仅两处后端冗余接口前端未调用。
- 最需要解决的风险：dev 默认数据源指向业务库 `photography_rental`；真实 API 测试必须与 Phase 5 Mock E2E 严格分离。

本轮独立复核：

- 审计主体结论与当前代码、配置、数据库状态一致。
- 发现一处误报：报告称 dev 默认密码与实际凭据不一致，本轮实测默认密码可以连接，详见第 8 节。
- 发现一处统计口径差异：前端 `api/index.js` 实际导出 43 个函数，审计报告写 45 个；不影响“前端调用均有后端对应”的结论。

## 3. 已确认的设计决策

### 3.1 视觉方向

采用方案 C：

**Editorial / Minimal / Elegant / Warm / Professional**

中文理解：编辑式设计、极简、优雅、温暖、专业，具有摄影工作室气质。参考现代专业摄影工作室、摄影作品集和精品创意服务平台，而不是传统电商模板或普通管理后台。

### 3.2 配色与 tokens

以暖色中性色为基础：

| 用途 | Token |
|---|---|
| 页面背景 | `#F5F1EA` |
| 表面 | `#FFFFFF` |
| 次级表面 | `#EAE4DA` |
| 主文本 | `#292824` |
| 次文本 | `#777168` |
| 边框 | `#DED8CE` |
| 品牌主色 | `#6D5A48` |
| 品牌强调 | `#A58D78` |
| 价格色 | `#96552F` |
| 成功 | `#387651` |
| 警告 | `#A4691C` |
| 危险 | `#B23A35` |
| 信息 | `#4D6472` |

减少大面积深蓝、鲜艳蓝色按钮、高饱和渐变、过度阴影、装饰性过强的卡片和不必要的彩色信息面板。

### 3.3 布局原则

- 大量留白、清晰排版层次、合理内容宽度。
- 统一页面间距、按钮与表单风格、圆角和边框体系。
- 用户端突出摄影作品与服务，管理端采用现代 SaaS 管理系统风格。
- 管理端与用户端保持配色和设计语言一致，但允许不同的信息密度和布局结构。

### 3.4 业务契约冻结

以下内容不得为了视觉改造随意修改：

- 路由路径、路由名称、守卫 meta。
- API 路径、请求方法、请求体和响应 envelope。
- 订单 payload：`startTime`、`endTime`、`remark`、`items[{resourceType, resourceId, quantity}]`。
- 价格计算和订单状态派生逻辑。
- E2E 断言依赖的文案、testid、快照列和订单号标题。

### 3.5 Phase 6.2 冻结

Phase 6.2 已人工验收通过。除非后续发现明确缺陷，否则不主动回头修改已验收页面。若发现疑似问题，先说明问题、影响、是否真实缺陷、是否影响毕业设计、是否必须现在修复，再等待确认。

## 4. 当前前端架构

### 4.1 目录结构

```text
frontend/src
├── api/
│   ├── index.js          # 43 个 API 导出函数
│   ├── request.js        # axios 实例、拦截器、401 处理
│   ├── requestError.js   # 错误消息与去重标记
│   └── requestError.test.js
├── components/
│   ├── AppPage.vue
│   ├── AsyncSection.vue
│   ├── ResourceImage.vue
│   ├── PriceDisplay.vue
│   ├── StatusTag.vue
│   └── SectionHeader.vue
├── router/index.js       # 路由与守卫
├── store/user.js         # Pinia 用户状态
├── styles/
│   ├── tokens.css        # 设计 tokens
│   └── admin.css         # 管理端共享样式
├── utils/
│   ├── orderRules.js
│   ├── orderRules.test.js
│   └── personnel.js
├── views/
│   ├── Home.vue
│   ├── Equipment.vue
│   ├── EquipmentDetail.vue
│   ├── PersonnelList.vue
│   ├── PersonnelDetail.vue
│   ├── Orders.vue
│   ├── OrderDetail.vue
│   ├── Login.vue
│   ├── Layout.vue
│   └── admin/
│       ├── Dashboard.vue
│       ├── EquipmentManage.vue
│       ├── CategoryManage.vue
│       ├── PersonnelManage.vue
│       ├── OrderManage.vue
│       ├── Charts.vue
│       └── MaintenanceManage.vue
├── App.vue
├── main.js
└── style.css
```

路由表包含 `/login` 和 18 条实际业务路由，合计 19 个路由条目；Phase 6 报告中的“18 条实际路由”是业务路由口径。

### 4.2 请求层

- Axios 实例：`baseURL: '/api'`，`timeout: 10000`。
- Vite 代理：`/api` 和 `/uploads` 均代理到 `http://localhost:8080`。
- 请求拦截器：从 `localStorage` 读取 `token`，非 `/auth/` 请求自动附加 `Bearer` 头。
- 响应拦截器：`code === 200 || success === true` 视为成功；业务失败弹 `ElMessage` 并 reject。
- 401 处理：仅对带 token 的受保护请求清理本地登录态，广播 `auth-expired` 并跳转 `/login`；登录接口自身的 401 不触发跳转。
- 网络错误提示“网络错误，请稍后重试”。

### 4.3 路由与权限

- `requiresAuth`：未登录跳 `/login`，用于我的订单和订单详情。
- `requiresAdmin`：未登录跳 `/login`；已登录非 ADMIN 跳 `/home`，用于全部管理页面。
- 前端守卫只是导航层，接口层权限由后端 `/api/admin/**` 的 `hasRole("ADMIN")` 强制。
- 路由采用懒加载。

### 4.4 状态管理

- 只有 `store/user.js` 一个 Pinia store。
- Token、userId、role、username、realName 存储在 `localStorage`。
- `isLogin = !!token`，`isAdmin = role === 'ADMIN'`。
- 提供 `login`、`register`、`fetchUserInfo`、`logout`，监听 `auth-expired` 统一登出。

### 4.5 构建与测试

| 项目 | 配置 |
|---|---|
| 开发 | `npm run dev`，Vite 端口 5173 |
| 构建 | `npm run build` |
| 单元测试 | `npm test`，Node 内置测试 |
| E2E | `npm run test:e2e`，Playwright，`testDir: ./e2e`，单 worker，baseURL `http://127.0.0.1:4173` |
| E2E 启动 | webServer 自动拉起 Vite dev，端口 4173 |

现有 `frontend/e2e/phase5.spec.js` 共 430 行，通过 `page.route('**/api/**')` 安装全量 API Mock。它是浏览器交互回归测试，不是真实后端集成测试。

### 4.6 后端配置要点

- 默认 profile 为 `dev`，端口 8080。
- `application-dev.yml` 默认数据源为 `jdbc:mysql://localhost:3306/photography_rental`，可用 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 覆盖。
- JWT 过期 24 小时；订单状态刷新 60 秒。
- 上传目录 `../uploads/`，前端静态目录 `../frontend/dist/`。
- CORS 允许 `localhost:5173/5174` 和 `127.0.0.1:5173/5174`。
- 生产配置 `application-prod.yml` 全部凭据强制环境变量，`ProductionConfigurationValidator` 拒绝开发默认值。
- Flyway 只作为 Maven 插件存在，`pom.xml` 中没有运行时 `flyway-core` 依赖，因此应用启动不会自动迁移。

## 5. 已有共享组件

| 组件 / 样式 | 职责 | 备注 |
|---|---|---|
| `AppPage.vue` | 页面最大宽度、padding、标题、副标题、actions/toolbar/default/footer 插槽 | 所有页面应优先复用 |
| `AsyncSection.vue` | Loading、Empty、Error、Success 四态，错误态 Retry | 不绑定 API、不弹全局 Toast，避免重复提示 |
| `ResourceImage.vue` | JSON 图片字符串、URL、data URI 解析；加载骨架；失败优雅占位 | 已接入 Home、Equipment、EquipmentDetail、PersonnelList、PersonnelDetail |
| `PriceDisplay.vue` | 统一 ¥ 符号、金额、单位、字号层级、tabular numerals | 替代页内重复价格样式 |
| `StatusTag.vue` | 统一业务状态标签映射 | 包含 18 种状态映射 |
| `SectionHeader.vue` | 统一区块标题 | 详情页、管理页复用 |
| `tokens.css` | 设计 tokens 和 Element Plus 变量映射 | 全站颜色、字体、间距、圆角、阴影、焦点环 |
| `admin.css` | 管理端共享样式层 | `admin-page`、`toolbar`、`table-card`、`admin-table`、`filter-chip`、`pagination` |

尚未建立但 6.0 审计曾规划的组件：

- `FilterChips.vue`：当前筛选 chips 仍由页面和共享 CSS 实现，没有独立组件。
- `ResourceCard.vue`、`BookingForm.vue`、`MoneyText.vue`、`PagePager.vue`：属于后续阶段可选抽取项，不是当前缺陷。

后续页面改造应优先复用现有 tokens、`AppPage`、`AsyncSection`、`ResourceImage`、`PriceDisplay`、`StatusTag`、`SectionHeader` 和 `admin.css`，不要重新实现重复功能。

## 6. 已知遗留问题

### 6.1 Phase 6.3 必须先处理

| 优先级 | 问题 | 说明 |
|---|---|---|
| P0 | dev 默认数据源指向业务库 | `application-dev.yml` 默认连接 `photography_rental`。真实联调必须用 `DB_URL` 显式指向专用测试库，否则不得启动后端 |
| P0 | Mock 与真实 API 测试隔离 | 现有 E2E 全量 Mock，真实 API 测试必须使用独立 spec，不能复用 `installApiMocks` |
| P0 | 真实 API 测试尚未编写 | 6.3.2 需要覆盖登录、用户信息、器材、租赁、摄影师、化妆师、订单、管理端 CRUD、维保、统计、图片 |
| P1 | 专用测试库选择 | 已有 9 个 `photography_rental_phase*_test_*` 库；6.3.1 需确定新建 phase6 库或复用最新 phase5 库 |
| P1 | 凭据来源 | 审计报告称默认密码失配，本轮实测不成立；6.3.1 仍需在方案中明确使用环境变量，不修改 yml |

### 6.2 后续前端优化

| 优先级 | 问题 | 建议阶段 |
|---|---|---|
| P1 | 真实摄影素材尚未引入 | 6.4 |
| P1 | 独立 AdminLayout 未建立 | 6.5 |
| P1 | 移动端订单卡片形态未实现，390px 下表格列被收纳 | 6.5 |
| P1 | `/equipment?categoryId=` query 未消费 | 6.4 或 6.5 |
| P1 | ECharts 和 Element Plus 图标全量引入，构建存在大 chunk warning | 6.6 |
| P1 | `vue-echarts` 已安装但源码未引用 | 6.6 |
| P1 | 登录成功固定跳 `/home`，未处理原始 redirect | 6.5 或 6.6 |
| P1 | `getUserInfo()` 已封装但无页面调用，角色刷新依赖 localStorage | 6.5 或 6.6 |
| P2 | 没有管理员用户管理页面，仅后端接口和前端封装 | 产品需要时再做 |
| P2 | 后台器材上传无图片列表、预览和删除 | 6.5 或 6.6 |
| P2 | 维保管理只能输入器材 ID | 6.5 |
| P2 | 部分管理页缺少页面级错误态 | 6.5 或 6.6 |
| P2 | Charts 窗口 resize 后不重绘 | 6.6 |
| P2 | 无障碍、键盘焦点、对比度系统检查 | 6.6 |

### 6.3 冻结与不返工原则

Phase 6.2 已验收页面默认冻结。上表中的视觉偏好和后续优化，不构成重新打开 6.2 的理由。只有明确缺陷、业务回归或验收失败才进入修复流程。

## 7. 当前 Git 工作区状态

### 7.1 基线

| 项目 | 状态 |
|---|---|
| 当前分支 | `main` |
| 与远端关系 | `ahead 2` |
| HEAD | `5a82eee unversioned files push` |
| Modified | 48 |
| Untracked | 58 |
| Staged | 0 |
| 变更总数 | 106 |

本报告新增后，Untracked 变为 59，总数变为 107。

### 7.2 变更分布

| 区域 | 条目数 |
|---|---|
| `backend` | 61 |
| `frontend` | 34 |
| 根目录文档、配置、`docs`、`uploads`、`.github` | 11 |

根目录 11 条包括：`.github/workflows/ci.yml`、`.gitignore`、`README.md`、`PROJECT_ANALYSIS_REPORT.md`、`docs` 下 1 条、`uploads` 下 1 条，以及 6 份 Phase 6 报告中的 5 份既有报告和 6.3.0 审计报告。本报告是该区域新增的第 12 条根级文件变更。

### 7.3 工作区保护规则

以下操作禁止执行：

- `git reset`、`git checkout --`、`git restore`、`git clean`、`git stash`、`git add`、`git commit`。
- 未经批准的 Git 写操作、批量文件删除、文件覆盖、清理 `uploads`、删除未知文件。
- 重建、删除、覆盖数据库；对业务库执行测试写入。
- 为了让 Git 状态变干净而删除现有文件。
- 把之前阶段的未提交修改当成当前阶段的新增修改。
- 自动整理或格式化大量历史文件。

每个阶段开始前必须检查分支、Modified、Untracked、Staged，记录工作区基线，确认数据库环境和服务状态。每个阶段结束后必须区分历史修改与当前修改，检查未跟踪文件、意外文件变化和数据库变化。

## 8. Phase 6.3 执行建议

### 8.1 对 Phase 6.3.0 的独立复核

结论：**总体通过，可以进入 6.3.1，但报告有一处需要修正。**

已核实的内容：

- Git 基线：`main`，ahead 2，HEAD `5a82eee`，106 条变更，48 Modified、58 Untracked、0 Staged。
- 项目结构：`frontend/src` 36 个文件，后端主代码 77 个 Java 文件，测试 23 个 Java 文件。
- 前端 API：`api/index.js` 实际导出 43 个函数；审计矩阵逐项列出了后端对应关系，本轮抽查认证、订单、管理端、上传等关键路由，未发现前端有后端缺失的接口。
- 请求层：`request.js` 的 baseURL、token 注入、401 处理与审计描述一致。
- 安全配置：`SecurityConfig` 的公开白名单、`/api/admin/**` 和 `/api/upload` 的 ADMIN 要求与审计描述一致。
- Flyway：`pom.xml` 只有 Maven 插件，没有运行时 `flyway-core`，应用启动不会自动迁移。
- 数据库：MySQL 运行中；9 个专用测试库存在；业务库和最新 phase5 测试库均为 12 张表；业务库 Flyway 历史为 V2/V3，phase5 final 为 V1/V2/V3。
- 截图：`visual-audit/phase-6-1` 30 张，`visual-audit/phase-6-2` 70 张。
- 端口：8080 和 5173 未监听，与审计一致。

需要修正的内容：

| 审计结论 | 本轮实测 | 处理建议 |
|---|---|---|
| dev 默认密码与实际凭据不一致，启动必须用 `DB_PASSWORD` 覆盖 | 使用 `application-dev.yml` 默认密码分别连接 `localhost` 和 `127.0.0.1`，`SELECT 1` 均成功 | 该风险不成立。6.3.1 仍建议通过环境变量显式传入，保持配置清晰，但不需要修改 yml 默认值 |
| 前端 45 个 API 定义 | `api/index.js` 实际 43 个导出函数 | 统计口径差异，不影响“前端调用均有后端对应”的结论 |

审计没有覆盖、需要 6.3.1 补上的内容：

- 专用测试库的最终选择和命名。
- 测试数据唯一标识、专用账号、专用器材、专用人员、专用订单的设计。
- 数据追踪、清理和不覆盖正式业务数据的策略。
- 真实 API 测试文件与现有 Mock E2E 的隔离方式。

### 8.2 进入 6.3.1 的前置条件

1. 人工确认 Phase 6.3.0 验收通过。
2. 确认专用测试库目标。建议新建 `photography_rental_phase6_test_20261210_01`，或经人工确认后复用 `photography_rental_phase5_test_20261209_final`。
3. 确认凭据来源。本地默认密码已实测可用；6.3.2 启动后端时仍通过 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 环境变量显式传入，不修改 `application-dev.yml`，不把密码写入新文件。
4. 确认 Mock 与真实测试隔离。真实 API 测试使用独立 spec，不调用 `installApiMocks`；原 `phase5.spec.js` 和 11 条 Mock 用例保持原样。
5. 确认测试数据策略。所有测试数据使用唯一前缀，专用测试账号、专用器材、专用人员、专用订单可追踪、可清理，不覆盖正式业务数据。

### 8.3 Phase 6.3.1 的范围

6.3.1 只交付测试方案，不修改业务代码，不启动后端，不写数据库。

交付物：`PHASE_6_3_1_TEST_PLAN.md`。

建议内容：

1. 测试目标、范围和不在范围内的内容。
2. 环境矩阵：Node、npm、Java、Maven、MySQL、后端 8080、前端 5173。
3. 数据库目标：专用测试库名、Flyway V1 至 V3 迁移步骤、启动前 `SELECT DATABASE()` 验证。
4. 账号矩阵：普通用户、管理员、可选第二个普通用户，用户名和密码来源。
5. 数据矩阵：测试器材、摄影师、化妆师、订单的唯一命名前缀和字段约定。
6. API 测试用例：登录、用户信息、器材列表与详情、器材租赁、摄影师预约、化妆师预约、用户订单、管理端 CRUD、维保、统计、图片资源。
7. 真实 E2E 设计：独立 spec、独立 Playwright project 或独立运行命令，明确不安装 Mock。
8. 数据追踪与清理：记录创建的数据 ID，测试后按依赖顺序清理，或保留在专用库中作为回归基线。
9. 风险与回滚：误连业务库的预防、启动前检查、失败时的停止条件。
10. 验收标准：真实 API 全部通过、数据库记录可核对、权限边界正确、原 Mock E2E 仍通过。

### 8.4 Phase 6.3.2 至 6.3.5 的衔接

- 6.3.2：创建或指定专用测试库，执行 Flyway V1 至 V3，使用环境变量启动后端，先用只读查询确认当前数据库，再运行真实 API 测试。
- 6.3.3：模拟真实用户完成器材租赁、摄影师预约、化妆师预约、管理员订单处理，核对前端、API、后端业务、数据库记录、订单状态、关联关系和权限。
- 6.3.4：验证网络错误、超时、HTTP 500、Token 过期、图片异常、库存不足、非法预约时间、非法订单状态、重复提交、越权访问、非法数据、空值和边界值。
- 6.3.5：重新运行单元测试、构建、原 Mock E2E、真实 API 测试、核心业务回归、异常测试、数据库一致性检查和 Git 工作区检查，交付 `PHASE_6_3_FINAL_REPORT.md`，等待人工验收。

### 8.5 停止条件

完成 6.3.1 的测试方案后停止，等待人工确认。没有明确指令，不进入 6.3.2，不启动后端，不创建或写入数据库。

## 9. 后续阶段规划

| 阶段 | 目标 | 主要交付物 |
|---|---|---|
| 6.3.1 | 测试方案与数据隔离 | `PHASE_6_3_1_TEST_PLAN.md` |
| 6.3.2 | 真实 API 联调 | `PHASE_6_3_2_API_INTEGRATION_REPORT.md` |
| 6.3.3 | 完整业务流程回归 | `PHASE_6_3_3_BUSINESS_REGRESSION_REPORT.md` |
| 6.3.4 | 异常与边界测试 | `PHASE_6_3_4_EDGE_CASE_REPORT.md` |
| 6.3.5 | 最终回归与阶段验收 | `PHASE_6_3_FINAL_REPORT.md` |
| 6.4 | 真实摄影素材与图片体验 | 素材盘点、授权确认、图片体验优化 |
| 6.5 | 用户端和管理端结构完善 | 独立 AdminLayout、移动端订单卡片 |
| 6.6 | 整体细节打磨与最终验收 | 全路由截图、响应式验收、文档和发布检查 |

执行顺序固定：先完成 6.3 全部子阶段并人工验收，再进入 6.4。不得跳过 6.3 直接做视觉素材或布局重构。

## 10. 风险和注意事项

### 10.1 最高风险：误连业务库

`application-dev.yml` 默认数据源是 `photography_rental` 业务库。6.3.2 启动后端前必须显式设置：

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/photography_rental_phase6_test_20261210_01?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<本地凭据>"
```

启动后先执行只读确认：

```sql
SELECT DATABASE();
```

确认结果是专用测试库后，才能开始真实 API 测试。

### 10.2 凭据处理

- 本轮实测默认密码可用，但不应把密码写入报告、提交或新文件。
- 生产凭据必须走环境变量，`application-prod.yml` 已强制。
- 不修改 `application-dev.yml` 的默认值；如需修正，必须人工批准并单独记录。

### 10.3 Mock 与真实结果不得混用

- 现有 11 条 Playwright 用例是 API Mock，只能证明前端交互和视觉流程。
- 真实 API 测试必须独立文件、独立运行方式，不能安装 Mock。
- 汇报时必须明确区分“Mock 通过”和“真实联调通过”。

### 10.4 工作区保护

- 106 条历史变更全部保留，不清理、不覆盖、不重置。
- 每个阶段记录基线，区分历史修改和当前修改。
- 不自动提交、不自动暂存、不自动格式化历史文件。
- 不清理 `uploads`，不删除未知文件。

### 10.5 已验收内容冻结

- Phase 6.2 已人工验收通过，不主动返工。
- 路由、守卫、API、订单 payload、价格逻辑、E2E 断言和 testid 属于业务契约，不得为视觉改造随意修改。

### 10.6 报告结论的边界

- 历史测试结果来自既有报告，本轮未重新运行 `npm test`、`npm run build`、`npm run test:e2e` 或 Maven 测试。
- 本轮只做只读源码、配置、Git 和数据库元数据检查。
- 不把“审计通过”描述成“真实联调通过”。
- 不把“CI 已配置”描述成“CI 已通过”。

### 10.7 阶段纪律

- 先理解，再审计；先验证，再修改。
- 分阶段执行，逐阶段验收。
- 未经明确确认，不自动进入下一阶段。
- 不为了测试通过而删除断言、绕过验证或修改业务规则。

## 附录：本轮只读验证记录

| 检查项 | 结果 |
|---|---|
| Git 分支与 HEAD | `main`，ahead 2，`5a82eee` |
| Git 变更 | 106 条，48 Modified、58 Untracked、0 Staged |
| 前端源码文件 | `frontend/src` 36 个 |
| 后端主代码 | 77 个 Java 文件 |
| 后端测试 | 23 个 Java 文件 |
| API 导出 | 43 个函数 |
| 路由 | `/login` + 18 条业务路由，共 19 个条目 |
| 视觉截图 | Phase 6.1 30 张，Phase 6.2 70 张 |
| MySQL | 运行中，3306 可连接 |
| 默认密码连接 | `localhost` 与 `127.0.0.1` 均成功 |
| 测试库 | 业务库 + 9 个 `photography_rental_phase*_test_*` 库 |
| 业务库表数 | 12 |
| phase5 final 表数 | 12 |
| 业务库 Flyway | V2、V3 成功 |
| phase5 final Flyway | V1、V2、V3 成功 |
| 端口 8080 / 5173 | 未监听 |
| Redis 6379 | 未监听，审计结论为懒连接不阻断 |
| Node / npm | v24.16.0 / 11.13.0 |
| Java / Maven | 17.0.12 / 3.8.1 |

本轮未执行任何 Git 写操作，未修改任何既有文件，未对数据库执行写入。唯一新增文件为本报告。
