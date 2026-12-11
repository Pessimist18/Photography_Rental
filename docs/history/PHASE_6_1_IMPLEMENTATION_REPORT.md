# Phase 6.1 Implementation Report

日期：2026-12-10  
分支：`main`  
基线：执行前的当前工作区，而非干净 Git HEAD。执行前已完整阅读 `PHASE_6_FRONTEND_AUDIT.md` 并确认工作区存在大量前置未提交修改。

## 1. 执行前的 Git 保护检查

- 当前分支：`main`。
- 执行前工作区已有大量前后端未提交修改与新增文件。
- Phase 6.1 目标文件中，`frontend/src/views/Layout.vue`、`frontend/src/router/index.js`、`frontend/package.json` 已有前置修改；审计报告明确以当前工作区为基线。
- 未发现不可安全合并的文件冲突。执行过程保留全部前置修改，没有执行 reset、clean、checkout、stash、自动提交、自动暂存、删除未知文件、清理 uploads 或修改数据库。
- 本阶段实际修改只落在前端样式、外壳、试点页面、三个截图相关页面的视觉修正和 E2E 选择器适配，没有修改后端 Java、数据库、迁移、API URL、DTO、响应 envelope 或 JWT 逻辑。

## 2. 新增文件

- `frontend/src/styles/tokens.css`
- `frontend/src/components/AppPage.vue`
- `frontend/src/components/AsyncSection.vue`
- `frontend/scripts/phase6-visual-audit.mjs`
- `frontend/visual-audit/phase-6-1/`：30 张验收截图和 `visual-audit-results.json`
- `PHASE_6_1_IMPLEMENTATION_REPORT.md`

## 3. 本阶段修改文件

- `frontend/src/main.js`：引入 Design Tokens。
- `frontend/src/style.css`：全局基础排版、焦点、滚动保护、tabular numerals。
- `frontend/src/views/Layout.vue`：重构为响应式 AppShell。
- `frontend/src/views/Home.vue`：接入 AppPage / AsyncSection，并改为浅色编辑风格。
- `frontend/src/views/Equipment.vue`：接入 AppPage / AsyncSection，并统一列表视觉与状态处理。
- `frontend/src/views/Login.vue`：移动端自适应、暖色编辑风格。
- `frontend/src/views/PersonnelList.vue`：仅修正浅色外壳下的颜色、边框、卡片与价格对比度。
- `frontend/src/views/Orders.vue`：仅修正筛选、表格、分页的浅色主题样式与窄屏分页布局。
- `frontend/src/views/admin/Dashboard.vue`：统计卡和快捷入口改为响应式列宽，并修正浅色主题样式。
- `frontend/e2e/phase5.spec.js`：适配后台入口菜单；先打开“管理后台”，再验证数据看板、器材管理、分类管理入口，未删除或弱化断言。

前置已修改但本阶段未改动的文件包括 `frontend/src/router/index.js`、`frontend/package.json`、`frontend/package-lock.json` 等。所有 18 个路由与守卫逻辑保持不变。

## 4. Design Tokens 设计说明

新增 `frontend/src/styles/tokens.css`，通过 CSS Custom Properties 统一管理：

- 暖中性色：Background `#F5F1EA`、Surface `#FFFFFF`、Surface Secondary `#EAE4DA`。
- 文本与边界：Primary Text `#292824`、Secondary Text `#777168`、Border `#DED8CE`。
- 品牌：Primary 使用加深后的 `#6D5A48` 以保证按钮对比度；Accent 保留 `#A58D78` 用于装饰与高亮。
- 独立价格色：`--color-price: #96552F`，不与品牌主色复用。
- 独立状态色：Success、Warning、Danger、Info 均有主色和 soft 背景。
- 字体：系统栈优先尝试 Inter / Manrope，中文回退 Noto Sans SC、PingFang SC、Microsoft YaHei；大标题使用衬线 display 栈；`.numeric` 使用 tabular numerals。
- 间距、圆角、阴影、边框、内容最大宽度、Focus Ring、响应式断点均有 token。
- Element Plus 映射到同一套 primary、状态、背景、文本、边框、圆角、阴影与字体变量。

未引入外部字体 CDN。

## 5. AppShell 实现说明

`frontend/src/views/Layout.vue` 重构为：

- 桌面：左侧品牌、中间用户端导航、右侧登录状态 / 用户菜单 / 独立“管理后台”菜单。
- 用户端导航覆盖：首页、器材租赁、摄影师、化妆师、我的订单。未登录时“我的订单”隐藏，路由守卫逻辑不变。
- 管理端完整收纳 8 个入口：数据看板、器材管理、分类管理、订单管理、摄影师管理、化妆师管理、数据图表、维保管理。
- 移动端：Logo、汉堡按钮、Drawer 导航、用户登录状态、完整管理入口、退出登录。
- 当前菜单根据 route 精确或后台分组匹配高亮。
- 登录 / 退出逻辑保留，退出仍使用原有确认框。

## 6. AdminLayout 实现情况

本阶段评估后未建立独立 AdminLayout。原因：

- 当前 8 个管理路由是 `Layout.vue` 下的平级子路由，不是嵌套 `admin` subtree。
- 直接重排路由嵌套会影响守卫匹配、active link 与现有 E2E selector，属于审计中规划的 Phase 6.4 管理端信息架构工作。
- 本阶段已通过桌面“管理后台”菜单和移动端 Drawer 分组收纳所有入口，并验证管理页面可达。

后续 Phase 6.4 再建立独立 Sidebar、Header、Breadcrumb 与移动端 Drawer 更安全。

## 7. AppPage 与 AsyncSection

`AppPage.vue` 提供：

- 统一最大宽度、页面 padding、标题、副标题。
- 具名插槽：`actions`、`toolbar`、默认内容、`footer`。
- 移动端纵向堆叠，不耦合具体 API 或业务组件。

`AsyncSection.vue` 提供：

- Loading、Empty、Error、Success 四态。
- 错误态 Retry 按钮和 `retry` 事件。
- `loading`、`empty` 具名插槽，错误插槽暴露 `error` 与 `retry`。
- 不绑定 API、不修改 Axios 拦截器、不主动弹出错误 Toast，因此不会与全局提示重复；业务异常状态由页面显式保存并展示，不会被静默吞掉。

试点页面：`Home.vue`、`Equipment.vue`。

## 8. 响应式适配说明

- 保留 `html/body overflow:hidden` 与 Layout 内部滚动容器的既有耦合，未直接删除后未验证；AppShell 使用 `100dvh` + 内部 `overflow-y:auto`。
- `.main-content` 增加横向溢出保护。
- Login 在 899px 以下切换为上下结构，品牌区收紧，右侧表单区独立纵向滚动，390px 不再固定 480px 宽导致溢出。
- Home、Equipment、PersonnelList、Orders、Admin Dashboard 的关键网格、筛选、搜索、分页与列宽适配移动端。
- Admin Dashboard 固定 `span=6` 改为 `xs=24 / sm=12 / md=6`，固定 `span=12` 改为 `xs=24 / sm=12`。

多视口截图验证 390 / 768 / 900 / 1440。

## 9. 自动化测试结果

最终回归全部通过：

- `npm test`：8 passed, 0 failed。
- `npm run build`：构建成功。保留原有大 chunk warning，主要来自 ECharts 与图标 / 组件按需加载策略，属后续阶段任务。
- `npm run test:e2e`：11 passed, 0 failed。

现有 Playwright E2E 仍使用 API mock，不是真实后端集成测试；本次如实保留该测试边界。

## 10. Playwright 截图与检查结果

截图目录：`frontend/visual-audit/phase-6-1/`。

覆盖页面：

- 首页 `/home`
- 器材商城 `/equipment`
- 摄影师列表 `/photographers`
- 化妆师列表 `/makeup-artists`
- 用户订单 `/orders`
- 管理后台 `/admin`
- 登录 `/login`

视口：390、768、900、1440。共 28 张页面截图，另附 390px Drawer 与退出确认弹窗 2 张截图。

机器检查结果见 `visual-audit-results.json`：

- 29 项检查，横向溢出均为 `false`。
- 有内容溢出的页面可正常滚动；设备视口本身未横向溢出。
- 390px Drawer 打开正常，页面无横向溢出。
- 390px 退出确认弹窗边界约为 left 16 / right 374 / top 351 / bottom 479，`withinViewport: true`。
- 首次 Tab 后外壳页面焦点到达品牌链接，登录页焦点到达用户名输入，Drawer 检查中焦点到达按钮；全局 `:focus-visible` 有明显焦点环。

人工复核截图后修正了三类视觉回归：Admin Dashboard 390px 固定列溢出，PersonnelList / Orders / Dashboard 旧深色文本在新浅色背景上对比度不足。

## 11. 功能兼容性

已确认或由 E2E 回归覆盖：

- 登录成功后进入 `/home`，登录请求契约不变。
- 退出确认、登录态清理与原有行为一致。
- 用户端导航三项核心业务入口完整：器材租赁、摄影师、化妆师。
- 我的订单入口保留；未登录时入口隐藏但路由守卫不变。
- 管理端所有原有入口保留，未删除管理路由。
- `/admin/equipment` 未登录跳登录、普通用户跳首页的权限行为通过。
- 器材新增、编辑、库存调整，分类新增、编辑、删除，订单详情、取消、创建订单等 E2E 仍通过。
- 没有新增业务能力，没有伪装购物车或个人中心。

## 12. 已知问题与未完成事项

- AdminLayout 未建立，留给 Phase 6.4。
- 仅 Home / Equipment 接入 AsyncSection；其他页面的页面级错误态与重试仍属后续阶段。
- Detail、OrderDetail、其余 admin 页面仍是旧视觉实现，只对本次截图暴露的 PersonnelList、Orders、Dashboard 做了兼容修正。
- Equipment 的 `/equipment?categoryId=` query 仍未消费，这是审计和 Phase 6.1 要求中明确属于 Phase 6.2 的任务，本次不提前扩大范围。
- 大标题与图形仍依赖排版与系统颜色，还没有引入真实摄影资产；资源图片组件也留在 Phase 6.2。
- ECharts、Element Plus 图标仍全量引入，生产构建存在大 chunk warning，属 Phase 6.5。
- Login 成功仍固定跳 `/home`，未处理原始 redirect，本阶段未扩展该行为。
- Playwright 截图脚本使用固定 mock 数据；自动化 E2E 仍是浏览器交互 mock 测试，不能替代真实后端联调。

## 13. 最终 Git 工作区状态摘要

当前分支仍为 `main`，工作区保持未提交状态。

本阶段新增了上述第 2 节列出的文件；本阶段修改了第 3 节列出的文件。工作区仍保留执行前已存在的大量后端、前端、测试、文档和 uploads 相关未提交修改与新增文件，全部未被清理或覆盖。

本阶段到此停止，等待人工验收，不进入 Phase 6.2。
