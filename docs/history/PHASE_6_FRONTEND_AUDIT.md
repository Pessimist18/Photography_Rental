# Phase 6.0 — 前端重构前审计

审计日期：2026-12-10  
审计范围：`frontend/` 及其当前调用的后端控制器与 DTO。  
审计方式：只读源码检查。除本报告文件外，未修改任何现有文件、测试、数据库、上传数据或 Git 状态。  
审计基线：当前工作区，不是干净的 Git HEAD。`git status` 显示前后端均有大量未提交修改和新文件，本报告以这些工作区文件为实际基线。

## 1. 总览

当前前端已经具备完整的业务骨架：18 个路由、16 个 Vue 视图文件、统一 Axios 响应拦截、JWT 登录态、路由守卫、用户预约流和管理端 CRUD。Phase 5 新增的摄影师/化妆师列表、详情、预约和管理页已经接入真实 API。

但前端仍是“页面内实现优先”，不是组件化设计系统：

- 没有 `src/components/` 目录，没有自定义公共组件。
- 卡片、表格、筛选器、弹窗、分页、深色 Element Plus 覆盖样式在多个页面重复。
- 全局视觉只有少量硬编码的深色/蓝色/琥珀色组合，没有 design tokens、字体系统、统一间距和语义色板。
- 用户端缺少独立分类页、搜索页、购物车和个人中心；分类实际是 `Equipment.vue` 内的筛选器，搜索也是页内输入。
- Playwright E2E 全部通过 `page.route('**/api/**')` 拦截 API，使用固定假数据，不能描述为真实后端集成测试。

## 2. 页面结构审计

### 2.1 实际路由与页面

路由定义见 `frontend/src/router/index.js:7-124`。`/` 在 `frontend/src/router/index.js:15-17` 重定向到 `/home`。

| 实际路径 | Vue 文件 | 当前功能 | 完成程度 | 主要问题 |
| --- | --- | --- | --- | --- |
| `/login` | `frontend/src/views/Login.vue` | 登录、注册；表单校验；登录成功后进入 `/home` | 较完整 | 登录成功固定跳 `/home`，丢失守卫前的目标地址；无移动端断点；左侧品牌区是渐变而非真实摄影场景；注册手机号必填但后端允许为空 |
| `/home` | `frontend/src/views/Home.vue` | Hero、分类入口、摄影师/化妆师入口、热门器材前 8 条 | 部分完成 | 首页无 loading/空/错误面板，失败只 `console.error`；分类点击 `/equipment?categoryId` 但目标页不读 query；热门器材可能展示占位空 `el-image`；Hero 是渐变，不是器材资产 |
| `/equipment` | `frontend/src/views/Equipment.vue` | 器材列表、关键词搜索、分类筛选 | 部分完成 | 未分页；不消费 `route.query.categoryId`；接口失败无页面级错误态；不可租/维修项仍可进入详情 |
| `/equipment/:id` | `frontend/src/views/EquipmentDetail.vue` | 器材图片、价格、押金、库存、时间/数量/备注并创建订单 | 较完整但 UX 粗糙 | 未 `watch route.params.id`；没有 `el-form rules`；不主动禁用 OFF_SALE/MAINTENANCE 或库存 0；开始时间未禁用过去；无价格预估；仅展示 JSON 数组第一张图 |
| `/photographers` 与 `/makeup-artists` | `frontend/src/views/PersonnelList.vue` | 按路由 meta 渲染摄影师或化妆师列表；关键词搜索；进入详情 | 较完整 | 后端用户列表不分页，前端也没有分页；加载失败无页面级错误态；卡片入口是整卡点击，内层按钮没有独立语义 |
| `/photographers/:id` 与 `/makeup-artists/:id` | `frontend/src/views/PersonnelDetail.vue` | 人员详情、价格/押金、可预约状态、时间预估、创建订单 | 最接近目标体验的页面 | 日期按“floor + 1”预估，需持续与后端计费口径对齐；错误仍是 toast 而非页面结果态；无作品集/档期可视化 |
| `/orders` | `frontend/src/views/Orders.vue` | 我的订单分页、状态筛选、取消、归还 | 较完整 | 桌面表格形态不适合移动端；接口失败无页面级错误态；金额未统一两位小数 |
| `/orders/:id` | `frontend/src/views/OrderDetail.vue` | 用户订单详情；`adminOrder` meta 下也服务 `/admin/orders/:id` | 最完整 | 展示快照与派生状态较准确；但明细在窄屏仍是横向表格；没有取消/归还等上下文操作 |
| `/admin` | `frontend/src/views/admin/Dashboard.vue` | 器材/订单/用户/待审统计、快捷入口、最近订单 | 基本完成 | `getDashboard()` 无 catch；4 列统计与 2 列入口无响应式断点；用户只显示 ID |
| `/admin/equipment` | `frontend/src/views/admin/EquipmentManage.vue` | 器材分页/搜索、新增、编辑、库存调整、单图上传 | 功能最完整但文件最大 | 595 行单文件；表格/表单/三个弹窗未组件化；原生 `input[type=file]`；无图片列表/预览/删除；弹窗固定宽度；状态独立接口未被页面使用 |
| `/admin/categories` | `frontend/src/views/admin/CategoryManage.vue` | 分类分页数据实际为全量列表，新增/编辑/删除 | 较完整 | 分类 icon 只是文本，未与用户端图标建立映射；Home 又按中文名硬编码 emoji |
| `/admin/photographers` 与 `/admin/makeup-artists` | `frontend/src/views/admin/PersonnelManage.vue` | 人员分页/搜索、新增、编辑、删除 | 较完整 | 头像只能输入 URL，无上传；表单无 `ref/rules`，只手工校验；442 行页面承载两类资源配置 |
| `/admin/orders` | `frontend/src/views/admin/OrderManage.vue` | 订单分页、状态筛选、通过、拒绝、详情 | 基本完成 | 通过没有二次确认；列表只有用户 ID；接口失败无页面级错误态；无关键词搜索 |
| `/admin/orders/:id` | `frontend/src/views/OrderDetail.vue` | 管理员订单详情，含用户信息、明细快照 | 较完整 | 与用户详情共用组件但通过 meta 分支 API；管理员无法在详情页审批 |
| `/admin/charts` | `frontend/src/views/admin/Charts.vue` | 近 7 天收入趋势、订单状态分布、器材租赁统计/Top5 | 基本完成 | 全量引入 ECharts；窗口 resize 后图表不重绘；接口失败只有 toast 和 console；布局列数固定 |
| `/admin/maintenance` | `frontend/src/views/admin/MaintenanceManage.vue` | 维保分页、状态筛选、新建记录、开始/完成 | 基本完成 | 只能输入器材 ID；`handleCreate()` 和 `handleAction()` 没有 catch；取消 `ElMessageBox` 也会变成未处理 rejection |

### 2.2 用户要求中当前不存在或不是独立页面的能力

以下不是虚构页面，而是当前代码中确实没有对应路由：

| 能力 | 当前实际位置 | 结论 |
| --- | --- | --- |
| 分类页面 | `Home.vue:20-35` 只做入口；`Equipment.vue:19-35` 是页内筛选 | 无 `/category/:id` 或 `/categories/:slug` |
| 搜索页面 | `Equipment.vue:4-17` 页内搜索 | 无 `/search` 路由 |
| 购物车 | 不存在 | 不应假设存在；当前 `OrderRequest` 支持多项，但前端只从详情页提交单项 |
| 用户个人中心 | 不存在 | `getUserInfo()` 已封装、store 有 `fetchUserInfo()`，但没有任何页面调用 |
| 独立页脚 | 不存在 | `Layout.vue` 只有 header 和 main |
| 管理员用户管理 | 不存在 | `getAdminUserList()` 已封装，后端有 `/api/admin/users/list`，但没有页面 |

## 3. 组件结构审计

### 3.1 自定义组件

仓库中不存在 `frontend/src/components/`。`rg "components/|defineAsyncComponent|import .*\.vue" frontend/src` 仅命中 `frontend/src/main.js:7` 的 `App.vue`。因此当前没有业务级公共组件。

### 3.2 现有结构性实现

| 结构 | 当前实现 | 复用评估 |
| --- | --- | --- |
| 导航栏 | `Layout.vue:4-58` 固定顶部导航；管理员直接平铺 6 个入口加人员下拉 | 必须重构。需要品牌区、用户菜单、移动抽屉、按场景分离用户端/管理端导航 |
| 页脚 | 不存在 | 可新增，不应在 Phase 6.1 强行塞入营销内容 |
| 侧边栏 | 不存在；管理端使用顶部导航 | 管理后台应引入稳定 sidebar/breadcrumb，减少顶部拥挤 |
| 商品/器材卡片 | `Home.vue:70-94` 与 `Equipment.vue:38-70` 重复实现，字段和图片 fallback 不一致 | 必须抽成统一 ResourceCard 或 ProductCard |
| 人员卡片 | `PersonnelList.vue:24-70` 单独实现 | 可作为 PersonnelCard 抽取 |
| 表格 | 用户订单、管理员订单、器材、分类、人员、维保、图表均页面内使用 Element Plus 表格，并各自深色覆盖 | 需要统一 TablePage/DataGrid 规则和移动端降级方案 |
| 表单 | 登录/注册、器材、分类有 rules；租赁/人员预约/维保/人员管理主要手工校验 | 应统一 FormSection/useFormSubmit，统一 rules、提交 loading 与错误处理 |
| 弹窗 | 器材 3 个、分类 1 个、人员 1 个、维保 1 个，均页面内定义 | 可复用弹窗外壳与 footer；不要过早把所有业务表单合并成一个巨型组件 |
| 分页 | Orders、EquipmentManage、PersonnelManage、OrderManage、Maintenance 各自实现 | PagePager 可复用；同时统一“重置到第 1 页”的语义 |
| 图片展示 | 用户端 `el-image` + emoji fallback；管理员器材缩略图用原生 `img`；上传无预览列表 | 需要 ResourceImage、ImageUploader；明确 JSON 字符串解析、空态、错误态、alt 和懒加载 |
| 状态/筛选 chip | 分类筛选、订单状态筛选、维保状态筛选重复 | 可抽 FilterChips |

### 3.3 复用与重构判断

短期可安全抽取：

1. `AppPage`：页面 padding、max width、标题、工具栏、loading/error/empty 组合。
2. `FilterChips`：当前分类/状态 chips 的重复交互。
3. `ResourceImage`：统一 `images` JSON 解析、第一图、fallback、错误态和 alt。
4. `MoneyText` / `DateTimeText`：当前金额与时间格式化分散且不一致。
5. `PagePager`：保留 Element Plus 分页契约，统一 size 变化重置逻辑。

必须先设计再抽取：

1. `ResourceCard`：首页与商城需要同一信息层级，不能继续出现两套卡片。
2. `BookingForm`：器材与人员共用时间、校验、预估、提交和 409 冲突展示；但两者数量规则不同。
3. `AdminDataTable`：需要同时处理桌面密度、固定列、空态、移动端卡片列表，不应只包一层 CSS。

## 4. API 接口审计

### 4.1 请求封装与响应契约

- API 封装集中在 `frontend/src/api/index.js`。
- Axios baseURL 是 `/api`：`frontend/src/api/request.js:8-11`。
- 前端调用 `/auth/login` 时，实际后端路径是 `/api/auth/login`。后端控制器均带 `/api` 前缀，例如 `AuthController` 为 `@RequestMapping("/api/auth")`。
- 后端成功响应结构来自 `backend/src/main/java/com/photography/rental/common/Result.java:10-30`：`{ code, message, data, timestamp }`。
- 后端分页结构来自 `backend/src/main/java/com/photography/rental/common/PageResult.java:8-22`：`{ records, total, page, size }`。
- 前端响应拦截器在 `code === 200` 时返回整个 envelope，页面普遍读取 `res.data`：`frontend/src/api/request.js:20-30`。
- 请求拦截器从 localStorage 读取 token；`/auth/` 请求不加 Authorization：`frontend/src/api/request.js:14-18`。
- 401 时只清理受保护请求导致的登录态，并广播 `auth-expired`：`frontend/src/api/request.js:34-54`。

### 4.2 页面实际调用的接口

下表路径均为前端函数路径；实际请求自动加 `/api` 前缀。

| API 函数 | 方法与实际地址 | 请求参数/体 | 响应 data | 当前调用页面 | 状态 |
| --- | --- | --- | --- | --- | --- |
| `login(data)` | POST `/auth/login` | `{ username, password }` | `LoginResponse`: token/userId/username/role/realName | Login -> user store | 已接入；登录成功只持久化到 store/localStorage |
| `register(data)` | POST `/auth/register` | `{ username, password, realName, phone }` | null | Login 注册表单 | 已接入；前端未提供可选邮箱字段 |
| `getCategoryList()` | GET `/categories/list` | 无 | `Category[]`: id/name/icon/sort/createdAt | Home、Equipment | 已接入；Home 忽略后端 icon |
| `getEquipmentList(params)` | GET `/equipment/list` | query: categoryId、keyword | `Equipment[]`: id/categoryId/name/brand/model/description/dailyPrice/deposit/stock/availableStock/images/status/createdAt/updatedAt | Home、Equipment | 已接入；images 是 JSON 字符串；公开列表只返回 ON_SALE |
| `getEquipmentDetail(id)` | GET `/equipment/:id` | path id | 同上单个 Equipment | EquipmentDetail | 已接入；页面未响应 id 变化 |
| `getPhotographerList(params)` | GET `/photographers/list` | query: keyword | `Photographer[]`: id/name/avatar/description/dailyPrice/deposit/status/createdAt/updatedAt/deleted | PersonnelList via `utils/personnel.js` | 已接入；无分页 |
| `getPhotographerDetail(id)` | GET `/photographers/:id` | path id | 单个 Photographer | PersonnelDetail | 已接入 |
| `getMakeupArtistList(params)` | GET `/makeup-artists/list` | query: keyword | `MakeupArtist[]`，字段同 Photographer | PersonnelList | 已接入 |
| `getMakeupArtistDetail(id)` | GET `/makeup-artists/:id` | path id | 单个 MakeupArtist | PersonnelDetail | 已接入 |
| `createOrder(data)` | POST `/orders/create` | `{ startTime, endTime, remark, items: [{ resourceType, resourceId, quantity }] }` | `Order` | EquipmentDetail、PersonnelDetail | 已接入；当前 UI 只提交单项 |
| `cancelOrder(id)` | PUT `/orders/cancel/:id` | path id | null | Orders | 已接入；仅 PENDING 时显示按钮 |
| `completeOrder(id)` | PUT `/orders/complete/:id` | path id | null | Orders | 已接入；RENTING/OVERDUE 时显示按钮 |
| `getMyOrders(params)` | GET `/orders/my` | query: status、page、size | `PageResult<Order>` | Orders | 已接入 |
| `getOrderDetail(id)` | GET `/orders/:id` | path id | `OrderDetailResponse`，含派生 paymentStatus/returnStatus/rentalDays/items | OrderDetail 用户分支 | 已接入 |
| `getDashboard()` | GET `/admin/dashboard` | 无 | `{ totalEquipment,totalOrders,totalUsers,pendingOrders,recentOrders }` | Dashboard | 已接入；页面无 catch |
| `getAdminEquipmentList(params)` | GET `/admin/equipment/list` | query: page、size、keyword | `PageResult<Equipment>` | EquipmentManage | 已接入 |
| `createEquipment(data)` | POST `/admin/equipment` | `EquipmentCreateRequest`: categoryId/name/brand/model/description/dailyPrice/deposit/stock/status | Equipment | EquipmentManage | 已接入 |
| `updateEquipment(id,data)` | PUT `/admin/equipment/:id` | `EquipmentUpdateRequest`，不含 stock | Equipment | EquipmentManage | 已接入 |
| `adjustEquipmentStock(id,stock)` | PUT `/admin/equipment/:id/stock` | `{ stock }` | Equipment | EquipmentManage | 已接入；冲突文案依赖后端 409 |
| `getAdminCategoryList()` | GET `/admin/categories/list` | 无 | `Category[]` | CategoryManage、EquipmentManage | 已接入 |
| `createCategory(data)` | POST `/admin/categories` | `{ name, icon?, sort? }` | Category | CategoryManage | 已接入 |
| `updateCategory(id,data)` | PUT `/admin/categories/:id` | 同上 | Category | CategoryManage | 已接入 |
| `deleteCategory(id)` | DELETE `/admin/categories/:id` | path id | null | CategoryManage | 已接入；被引用时后端 409 |
| `getAdminPhotographerList(params)` / `getAdminMakeupArtistList(params)` | GET `/admin/photographers/list`、GET `/admin/makeup-artists/list` | query: page、size、keyword | `PageResult<Photographer>` 或 `PageResult<MakeupArtist>` | PersonnelManage | 已接入 |
| `createPhotographer/createMakeupArtist(data)` | POST `/admin/photographers`、POST `/admin/makeup-artists` | `{ name, avatar?, description?, dailyPrice, deposit, status }` | Photographer / MakeupArtist | PersonnelManage | 已接入；后端服务内校验 |
| `updatePhotographer/updateMakeupArtist(id,data)` | PUT `/admin/photographers/:id`、PUT `/admin/makeup-artists/:id` | 同上 | null | PersonnelManage | 已接入 |
| `deletePhotographer/deleteMakeupArtist(id)` | DELETE `/admin/photographers/:id`、DELETE `/admin/makeup-artists/:id` | path id | null | PersonnelManage | 已接入；未完成预约时后端 409 |
| `getAdminOrderList(params)` | GET `/admin/orders/list` | query: page、size、status | `PageResult<Order>` | OrderManage | 已接入 |
| `approveOrder(id)` | PUT `/admin/orders/approve/:id` | path id | null | OrderManage | 已接入；无二次确认 |
| `rejectOrder(id)` | PUT `/admin/orders/reject/:id` | path id | null | OrderManage | 已接入；有确认 |
| `getAdminOrderDetail(id)` | GET `/admin/orders/:id` | path id | `OrderDetailResponse`，额外填充 `user` | OrderDetail 管理员分支 | 已接入 |
| `getCharts()` | GET `/admin/charts` | 无 | `{ revenueTrend, revenueTrendScope, hotEquipment, orderStatus }` | Charts | 已接入；hotEquipment 字段是 snake_case |
| `getMaintenanceList(params)` | GET `/admin/maintenance/list` | query: equipmentId、status、page、size；页面只传 status/page/size | `PageResult<MaintenanceRecord>` | MaintenanceManage | 已接入；equipmentId 筛选未暴露 |
| `createMaintenanceRecord(data)` | POST `/admin/maintenance/create` | `{ equipmentId, type, description, cost }` | MaintenanceRecord | MaintenanceManage | 已接入；错误处理不完整 |
| `updateMaintenanceStatus(id,status)` | PUT `/admin/maintenance/status/:id?status=` | query status | null | MaintenanceManage | 已接入；错误处理不完整 |
| `uploadImage(formData)` | POST `/upload` | multipart: file、equipmentId | URL string | EquipmentManage | 已接入；上传后刷新列表，无即时图片列表管理 |

### 4.3 已封装但当前页面未消费

| 前端封装 | 实际接口 | 结论 |
| --- | --- | --- |
| `getUserInfo()` | GET `/user/info` | 后端接口存在，store 也定义 `fetchUserInfo()`，但无页面/启动流程调用。可用于未来个人中心或刷新角色，但当前不是活跃链路 |
| `updateEquipmentStatus(id,status)` | PUT `/admin/equipment/status/:id?status=` | 后端与前端封装存在，但 EquipmentManage 通过新增/编辑表单状态字段覆盖，没有独立快捷状态操作 |
| `getAdminUserList(params)` | GET `/admin/users/list` | 后端和前端封装存在，但没有管理员用户页面 |

另有后端 `PUT /api/admin/equipment/images/:id` 见 `AdminController.java:118-126`，前端 `api/index.js` 未封装。它不是当前页面链路的一部分，不应在新 UI 中凭空假设其行为。

### 4.4 Mock 数据与接口完成度

- 运行时代码没有发现 Mock API。页面都通过 `frontend/src/api/request.js` 请求真实后端。
- `frontend/e2e/phase5.spec.js:100-315` 的 `installApiMocks(page)` 拦截 `**/api/**`，登录、器材、订单、后台等数据全部是测试 fixture。
- 因此 11 条 Playwright 用例是浏览器交互回归测试，不是真实后端集成测试。README 的说明也与此一致。
- 未发现前端为了新 UI 私自改写后端契约的情况；Phase 6 必须继续保持 `resourceType/resourceId/quantity`、快照字段、`PageResult` 和 `Result` envelope 不变。

## 5. UI/UX 体验审计

### 5.1 页面布局

用户端以最大宽度 1200-1440px 的居中容器为主；管理端同样是居中容器加页面内表格，而不是后台常见的稳定 sidebar。`Layout.vue:80-169` 固定 64px header，主内容通过 `margin-top` 和内部滚动承载页面。

问题：

- 用户端与管理端共享一个导航形态，管理员页面多时顶部链接拥挤。
- 详情页信息层级不统一：器材详情用 Element 卡片和 `el-row/el-col`，人员详情用语义 section 和 CSS grid。
- 首页和商城存在两套器材卡片；商城信息更完整，首页只显示名称、品牌/型号和价格。
- 缺少页脚、面包屑和清晰 secondary navigation，订单、分类、个人中心之间的空间关系不完整。

建议：

- 6.1 先建立 `AppShell` 与响应式导航，用户端保留横向主导航，管理端引入 sidebar/二级导航。
- 详情页统一为“媒体区 + 关键事实 + 预约面板 + 说明”的信息结构。
- 首页与商城共享 ResourceCard，首页只控制排序、数量和营销文案，不重复定义字段。

### 5.2 色彩与字体

当前主色集中在：

- 背景 `#0f172a`，卡片为低透明白色。
- 主操作和选中态为 `#3b82f6`。
- 价格为 `#f59e0b` 或 `#fbbf24`。
- 状态色使用 Element Plus 默认色。

问题：

- 没有语义 token，如 `--color-surface`、`--color-primary`、`--color-success`、`--space-*`。
- 大量 `rgba(255,255,255,0.4/0.45/0.5)` 文本，在深色背景上的对比度不稳定。
- 页面局部用 `!important` 覆盖 Element Plus，导致主题难以统一调整。
- 品牌图标大量使用 emoji，例如相机、包装、用户、镜头等，与专业器材租赁气质不一致。
- 没有声明品牌字体或中文数字字体策略，金额没有 tabular numerals。

建议：

1. 建立 CSS custom properties 和 Element Plus CSS variable 映射，先不改页面结构。
2. 语义色分成 neutral / primary / accent / success / warning / danger / info，价格使用 accent，不要让黄色同时承担品牌色和价格色。
3. 使用系统字体栈作为第一阶段安全方案，再评估 Inter/Manrope + Noto Sans SC；金额统一两位小数和 tabular numerals。
4. 用 Element Plus / lucide 风格 icon 替换界面 emoji。

### 5.3 留白、图片与卡片

用户端列表卡片高度固定为 260px，图片 140-180px；首页热门卡片也固定 260px。人员卡片为 220px 头像加文字区，视觉完成度高于器材卡片。

问题：

- 器材标题、品牌/型号、库存和价格之间的层级还不够商业；库存直接显示数字，缺少“可租/紧张/不可租”语义。
- `images` 只取第一项，没有 gallery、缩略图、aspect ratio、loading blur 或 alt。
- 图片缺失时使用 emoji 占位，不能建立摄影器材的专业感。
- 后台上传只返回成功并刷新表格，没有上传前预览、上传后列表、删除、排序或主图设置。
- 卡片 hover 有效，但键盘焦点/ARIA 不一致：人员卡片有 `tabindex` 和 Enter，器材卡片不可聚焦。

建议：

- 统一图片容器比例，如 4:3 或 1:1，禁止固定高度裁剪造成不一致。
- ResourceImage 解析 `images` JSON，展示主图、错误态和 fallback；列表至少提供数量指示。
- 后台引入 ImageUploader，仅消费现有 `/api/upload` 契约；是否做删除/排序需要后端确认，不得改契约。
- 商品卡使用真实照片、清晰状态 badge、价格、押金和库存语义，而不是只堆字段。

### 5.4 导航与移动端

`Layout.vue` 没有任何媒体查询。`style.css:4-15` 将 `html/body` 设置为 `height:100%; overflow:hidden`，实际滚动在 `Layout.vue:154-169` 的 `.main-content`。这种模式本身可用，但让 `Login.vue` 的 `height:100vh; overflow:hidden` 更危险。

问题：

- 管理员登录后顶部同时出现管理后台、器材管理、分类管理、维保管理、数据图表、人员管理和用户信息/退出，窄屏必然换行或溢出。
- `Login.vue` 左侧品牌区 `flex:1`、右侧固定 480px、表单固定 360px，但没有移动端断点；小屏可能挤压或裁切。
- 用户订单、管理员订单、器材管理、维保都是横向宽表格，固定列只在桌面有效，不适合手机。
- Dashboard 和 Charts 使用固定 `el-col :span`，没有移动端断点。
- Charts 初始化后没有监听 resize，窗口尺寸变化不会重绘。
- `OrderDetail.vue` 已用 resize 更新 descriptions 列数，是当前少数考虑窄屏的页面，但表格仍偏宽。

建议：

1. Header 采用品牌 + 主导航 + 用户菜单；管理端入口收进“后台”菜单或独立 `/admin` shell。
2. 小屏把横向表格降级为定义列表或卡片，优先处理订单和管理员核心表格。
3. 登录页改为单列自适应，移动端显示紧凑品牌区。
4. ECharts 增加 container resize 或使用按需引入的 Vue ECharts wrapper。

### 5.5 加载、空态、错误态与反馈

当前 `OrderDetail.vue:13-26` 是最完整的状态模型：skeleton、错误 `el-result`、404 分支、重新加载。多数列表页只有 `v-loading` 和空态，缺少错误态。

具体问题：

- `Home.vue:117-136` 失败只 console.error，页面继续渲染空区块。
- `Equipment.vue:102-113` 和 `PersonnelList.vue:94-104` 没有 catch；Axios 会 toast，但页面没有“重试”状态。
- `EquipmentDetail.vue:174-184` 加载失败后仍渲染空字段卡片。
- `PersonnelDetail.vue:157-169` 同样没有页面级 error result。
- `Dashboard.vue:110-114` 未 catch，`loading=false` 在 await 后；接口异常会产生未处理 rejection。
- `Charts.vue:157-176` catch 后只 console.error，页面没有错误重试。
- `Orders.vue:122-137`、`OrderManage.vue:134-148`、`MaintenanceManage.vue:164-178` 也没有页面级错误态。
- `MaintenanceManage.vue:196-219` 新建和状态流转没有 catch，取消确认框也会产生未处理 rejection。
- 提交反馈较好的位置：Login、EquipmentDetail、PersonnelDetail、EquipmentManage、CategoryManage、PersonnelManage 都有 submit loading。
- 审批/删除等多步操作确认不一致：拒绝、取消、归还、分类删除、人员删除有确认，管理员审批通过没有确认。

建议：

1. 统一 `AsyncSection` 或 `useAsyncTask`：loading、empty、error、retry 四态强制成对出现。
2. 保留 Axios 全局 toast，但页面必须提供 inline error/retry，特别是首屏和主表。
3. 所有 mutation 有 pending、success、failure、列表刷新策略；危险操作统一确认文案和按钮语义。
4. 409 库存/档期冲突应展示在预约表单附近，并给出“调整时间/数量”的下一步，而不只是 toast。

## 6. 技术风险审计

### 6.1 路由与登录状态

| 风险/事实 | 代码依据 | 影响 | Phase 6 处理原则 |
| --- | --- | --- | --- |
| 路由守卫只信任 localStorage 中的 token 和 role | `router/index.js:126-142`、`store/user.js:10-28` | 前端可被本地修改显示入口，但后端 `/api/admin/**` 会拒绝；不会造成真实授权，不过会造成误导性 UI | 登录后或进入受保护路由时可用现有 `/user/info` 刷新；不改后端契约 |
| 401 拦截会清理登录态并广播事件 | `request.js:34-54`、`store/user.js:47-57` | 机制合理 | 保留事件；UI 需区分“跳转登录”与“会话过期提示” |
| 登录成功固定 `/home` | `Login.vue:157-159`；守卫返回 `/login` 不带 redirect | 从订单/管理页过期后重新登录不能回到原目标 | 新增 route query 仅属前端导航状态 |
| JWT 存 localStorage | `store/user.js:17-28` | 有 XSS 暴露面；当前无独立 refresh | Phase 6 不建议顺手改认证架构；先减少第三方脚本和动态 HTML 风险 |
| `userInfo` 不刷新 | `store/user.js:40-43` 无调用方 | 角色变更/账号禁用时前端入口可能滞后 | 个人中心或 shell 启动时按需调用现有接口 |

### 6.2 Pinia 状态

当前只有 `frontend/src/store/user.js`。登录、角色、用户名和 realName 直接来自登录响应，localStorage 是唯一持久层。没有 catalog/filter/cart/ui store。

问题：

- 筛选状态不进 URL，刷新后丢失；商城和人员列表的关键词/分类都是页内 ref。
- 首页与商城各自请求分类和器材，没有共享缓存。
- 无购物车状态；当前业务只支持详情页单项下单。

建议：

1. Phase 6.1 只加 UI 偏好或 toast 之类的低风险 store，不要为了重构强行把所有页面状态集中。
2. 商城筛选优先同步 URL query，其次考虑轻量 catalog store。
3. 若产品确认需要购物车，使用现有 `OrderRequest.items[]` 做前端组合下单，不新增后端契约。

### 6.3 API 拦截器

拦截器已经处理 envelope、错误文案、401 过期和错误去重标记。`frontend/src/api/requestError.js` 也有 5 条 Node 单测覆盖。

残留风险：

- 响应 envelope 与 HTTP 错误都全局 toast；如果页面再做 inline error，必须继续使用 `shouldShowError()`，否则双重提示。
- 没有请求取消、去重、并发竞态保护。快速切换摄影师/化妆师详情时，旧响应可能覆盖新响应，尽管 `watch(fullPath)` 会重新加载。
- 没有统一 retry；失败页面也没有标准 retry。
- 10 秒 timeout 对上传可能偏紧，但当前上传限制 5MB，暂不是阻断项。

### 6.4 样式污染与 CSS 命名

所有 Vue 文件使用 `<style scoped>`，没有明显全局类污染；全局 `style.css` 只有 reset。但重构风险仍高：

- 大量 `:deep()` 和 `!important` 覆盖 Element Plus 表格、弹窗、输入框、描述列表。
- 相同的 `.page-container`、`.toolbar`、`.table-wrapper`、`.status-tag-filter`、`.pagination` 在页面间复制，类名相同但规则不同。
- 没有命名约定、层级约定或 utility 约定。
- `style.css` 全局 `overflow:hidden` 与局部滚动耦合，改动时容易破坏所有页面。

建议：先建立 `tokens.css` 和 Element Plus 变量映射，再逐页删除重复深色覆盖。不要在第一阶段全局清空样式。

### 6.5 依赖与包体

`frontend/package.json` 当前声明 Vue 3.5、Vite 8、Element Plus 2.14、Pinia 4、Vue Router 5、Axios 1.19、ECharts 6、vue-echarts 8、Playwright 1.65。

问题：

- `main.js:1-20` 全量注册 `@element-plus/icons-vue` 所有图标。
- `Charts.vue:46` 全量 `import * as echarts from 'echarts'`。
- `vue-echarts` 已安装但源码未引用，属于冗余依赖。
- 没有 ESLint、Prettier、stylelint、TypeScript或 Vue 单测工具；质量主要依赖 Node 单测和 Playwright。

建议：Phase 6 中先移除明确未用的 `vue-echarts`，再按需引入 Element icons 和 ECharts 模块。每项依赖变化都应单独提交并跑 build/E2E。

### 6.6 Playwright 测试覆盖

`frontend/playwright.config.js` 使用 Chromium、单 worker、开发服务器 4173。CI 会执行 Node 单测、build、安装 Chromium 和 Playwright。

已有 11 条 E2E：

1. 用户登录。
2. 器材列表。
3. 器材详情创建订单。
4. 用户订单详情。
5. 取消待审核订单。
6. 管理员登录并进入后台。
7. 管理员订单详情。
8. 器材新增/编辑/库存调整。
9. 分类新增/编辑/删除。
10. 未登录访问管理页跳登录。
11. 普通用户访问管理页跳首页。

未覆盖或只有假数据覆盖：

- Home、PersonnelList、PersonnelDetail。
- PersonnelManage、MaintenanceManage、Dashboard、Charts。
- 真实后端联调、并发档期冲突、上传文件流、401/403 页面态。
- 移动端视口、键盘可达性、图表 resize。

所有 E2E API 都被 `installApiMocks()` 替换，不能称为真实后端集成测试。CI 配置存在，但当前工作区有未推送/未运行记录时，不能声称 CI 已通过。

## 7. Phase 6.1 - 6.6 实施计划

以下计划不修改 API 契约，不删除功能，不覆盖测试。每个阶段都应保留现有路由或提供兼容重定向。

### Phase 6.1 — 设计系统与应用外壳

1. 目标  
   建立视觉 token、Element Plus 主题映射、字体/间距/语义色规范，重构 Layout 和导航，让用户端与管理端有清晰的入口层级，并修复全局滚动/移动端基础可用性。
2. 涉及文件  
   新增 `frontend/src/styles/tokens.css`、`frontend/src/components/AppPage.vue`、`frontend/src/components/AsyncSection.vue`、`frontend/src/components/FilterChips.vue`；修改 `frontend/src/main.js`、`frontend/src/style.css`、`frontend/src/App.vue`、`frontend/src/views/Layout.vue`。如引入 icon 按需注册，同步调整 `main.js`。
3. 修改范围  
   全局样式变量、AppShell、导航、滚动容器、基础状态组件。不改业务 API 和路由契约。
4. 依赖关系  
   无前置阶段；是 6.2-6.6 的共同基础。
5. 风险  
   Element Plus 深色覆盖变化影响所有表格/弹窗；`overflow:hidden` 改动可能改变整页滚动；导航 DOM/text 变化可能破坏 Playwright selector。
6. 验收标准  
   - 桌面 1440、平板 900、手机 390 无横向溢出。  
   - 管理入口在窄屏折叠且所有原路径可达。  
   - AppPage 支持 loading/error/empty/retry。  
   - 不再出现首页/商城各自定义基础色。  
   - 现有 Node tests、build、11 条 mock E2E 全部通过。
7. 测试方案  
   先跑 `npm test` 与 `npm run build`；补 Playwright 视口 smoke：390/768/1440 检查导航、首页、商城、订单、管理页；人工检查键盘焦点与 Element 弹层。

### Phase 6.2 — 商城、分类、搜索与资源卡

1. 目标  
   统一器材展示，修好分类入口，建立可扩展搜索/筛选信息架构和图片组件。
2. 涉及文件  
   新增 `frontend/src/components/ResourceCard.vue`、`ResourceImage.vue`；修改 `frontend/src/views/Home.vue`、`frontend/src/views/Equipment.vue`、`frontend/src/router/index.js`。如需要可新增 `/search` 重定向页，但不得虚构后端搜索能力。
3. 修改范围  
   Home 热门区、Equipment 筛选/列表、images 解析、URL query 同步、卡片可访问性。API 参数仍只能是 `categoryId`、`keyword`。
4. 依赖关系  
   依赖 6.1 的 token、AppPage、ResourceImage。
5. 风险  
   Home category card 的路径和 E2E 文案变化；`/equipment?categoryId` 修复会改变默认进入商城时的结果；图片比例变化影响列表密度。
6. 验收标准  
   - Home 分类点击后 Equipment 正确选中分类并可清除。  
   - 关键词/分类/刷新状态在 URL 可恢复。  
   - 图片有主图、fallback、error、alt 和懒加载。  
   - ON_SALE、OFF_SALE、MAINTENANCE 状态语义清晰；用户端公开数据仍以真实接口为准。  
   - 首页/商城使用同一 ResourceCard。
7. 测试方案  
   扩展 E2E：从 Home category 进入 Equipment、商城筛选、搜索、空结果、图片错误 fallback、移动端卡片；保留现有器材列表测试。

### Phase 6.3 — 详情预约与订单链路

1. 目标  
   统一器材与人员预约体验，形成清晰的费用预估、库存/档期冲突处理、订单列表和订单详情体验。
2. 涉及文件  
   新增 `frontend/src/components/BookingForm.vue`、`MoneyText.vue`、`StatusTag.vue`；修改 `EquipmentDetail.vue`、`PersonnelDetail.vue`、`Orders.vue`、`OrderDetail.vue`、`utils/orderRules.js` 及其测试。可新增 `/profile` 使用现有 `getUserInfo()`，但作为独立小任务，不与预约重构混合。
3. 修改范围  
   表单 rules、日期禁用、可用状态、数量上限、价格预估、409 展示、订单移动端信息架构。请求体继续使用现有 `OrderRequest`。
4. 依赖关系  
   依赖 6.1 状态组件、6.2 ResourceImage/MoneyText。
5. 风险  
   价格预估与后端 `ChronoUnit.DAYS.between + 1` 必须一致；日期/按钮文案是 E2E 依赖；订单表格改卡片可能影响现有取消测试。
6. 验收标准  
   - 不可预约资源禁用提交。  
   - 过去时间、空时间、结束早于开始、数量超库存有 inline 校验。  
   - 预估租金+押金口径与后端一致。  
   - 409 在表单附近解释冲突并允许修改。  
   - 用户订单在移动端可读；订单详情保留快照字段。
7. 测试方案  
   增加订单规则 Node cases；Playwright mock 409/库存不足/档期冲突；视口测试订单列表与详情；真实后端联调作为人工验收，不在 mock E2E 中冒充。

### Phase 6.4 — 管理端信息架构与表格/表单

1. 目标  
   建立后台 sidebar、列表页标准、表单/弹窗标准，拆分 EquipmentManage 巨型页面，提升管理员操作安全性。
2. 涉及文件  
   新增 `frontend/src/views/admin/AdminLayout.vue`、`components/admin/AdminTable.vue`、`AdminFilterBar.vue`、`EquipmentFormDialog.vue`、`StockDialog.vue`、`ImageUploadDialog.vue`；修改 admin 下 Dashboard、EquipmentManage、CategoryManage、PersonnelManage、OrderManage、MaintenanceManage、`router/index.js`。
3. 修改范围  
   管理端导航、页面容器、表格/表单/弹窗、审批确认、错误处理、移动端降级。API 路径、分页参数、DTO 字段不变。
4. 依赖关系  
   依赖 6.1 AppShell；建议在 6.2/6.3 的基础组件稳定后执行。
5. 风险  
   现有器材/分类 Playwright 依赖 testid、按钮名和弹窗结构；路由嵌套变化会触发守卫与 active link 变化；审批确认新增可能影响自动化脚本。
6. 验收标准  
   - 后台每页有标题、面包屑或 sidebar active、加载/错误/空态。  
   - EquipmentManage 单文件显著拆分且现有 CRUD/库存/上传功能不减。  
   - 审批、拒绝、删除等危险操作确认策略一致。  
   - 表格窄屏可读，弹窗在 390px 不溢出。  
   - 后端分页/过滤参数保持不变。
7. 测试方案  
   更新现有 E2E selector 后必须全量跑 11 条；新增管理员列表错误态、审批确认、移动端表格、维保失败态；`npm run build`。

### Phase 6.5 — 图片、性能、可访问性与响应式打磨

1. 目标  
   处理媒体资产、包体、ECharts、键盘/ARIA、对比度和全站移动端细节。
2. 涉及文件  
   `ResourceImage.vue`、`ImageUploader.vue`、`EquipmentManage.vue`、`PersonnelList.vue`、`PersonnelDetail.vue`、`Charts.vue`、`Dashboard.vue`、`package.json`、Vite 配置。
3. 修改范围  
   图片比例/懒加载/alt、上传预览与错误态、Element icons/ECharts 按需引入、移除未用 `vue-echarts`、图表 resize、ARIA/焦点、对比度修正。上传仍只调用现有 `/api/upload`。
4. 依赖关系  
   依赖 6.2 ResourceImage 和 6.4 后台组件结构。
5. 风险  
   按需引入 icon/图表可能遗漏组件；移除依赖需验证 lockfile；上传预览不能暗示存在后端删除/排序能力；对比度调整可能影响现有视觉验收。
6. 验收标准  
   - 主路由首屏与图表 chunk 不再全量注册所有 icon/echarts。  
   - 窗口 resize 后图表正确重绘。  
   - 图片均有可读替代文本和非 emoji fallback。  
   - 390px 核心流程无重叠/横向滚动。  
   - 键盘可完成浏览、筛选、预约、订单查看。
7. 测试方案  
   build 产物体积对比、Playwright 移动视口 smoke、键盘路径测试、axe 或人工 ARIA checklist、E2E 全量回归。

### Phase 6.6 — 回归、文档与发布

1. 目标  
   冻结功能范围，完成真实联调、缺陷修复、文档更新和发布准备。
2. 涉及文件  
   前端代码与测试修补；新增/更新 `frontend/README.md`、`docs/PHASE_6_CHANGELOG.md`；不修改后端契约与数据库迁移。
3. 修改范围  
   仅缺陷修复、测试补充、文档和发布配置说明。
4. 依赖关系  
   依赖 6.1-6.5 全部验收。
5. 风险  
   后期改动引入回归；真实后端数据与 mock fixture 不一致；构建产物/部署路径配置错误。
6. 验收标准  
   - Node 单测、build、mock Playwright 全绿。  
   - 至少完成一次真实后端手动联调清单：登录/注册、商城筛选、器材预约、人员预约、409、订单状态、后台 CRUD、上传、图表。  
   - 401/403、网络失败、空数据、长中文文本、大金额、390/768/1440 均验证。  
   - 文档明确 mock E2E 与真实集成测试的边界。  
   - Git 变更按阶段可回滚。
7. 测试方案  
   全量前端自动化 + 后端现有 Maven 测试；真实后端 smoke 手册；发布前在 staging 或本地隔离数据库验证，不得直接操作业务数据库。

## 8. 最终结论

### 8.1 当前前端整体评价

业务功能完成度高于 UI 系统完成度。核心租赁、人员预约、订单和管理流程已经存在，接口封装和错误拦截也有基础。最成熟的是 `OrderDetail.vue`、`PersonnelDetail.vue`、`CategoryManage.vue` 和 `PersonnelManage.vue`；最需要结构性重构的是 `Layout.vue`、`Home.vue`、`Equipment.vue` 和 595 行的 `EquipmentManage.vue`。

整体评分：**B-，业务可用，但商业视觉、组件化、移动端和状态一致性尚未达到 Phase 6 目标**。

### 8.2 最值得优先重构的页面

1. `Equipment.vue`：商城是核心转化入口；分类 query 断裂、无分页、无错误态。
2. `EquipmentDetail.vue`：预约决策与下单核心；状态/库存/日期/预估/冲突反馈不足。
3. `Layout.vue`：管理入口拥挤，无移动端方案，影响全站。
4. `Home.vue`：第一印象强，但无状态处理、图片弱、分类点击失效。
5. `admin/EquipmentManage.vue`：最复杂后台页，595 行，卡片/表单/上传/库存都耦合。
6. `Orders.vue` + `OrderDetail.vue`：交易闭环；移动端表格与操作链路需要重排。

### 8.3 推荐视觉设计方向

建议走“专业器材租赁 + 影像工作室”的方向，而不是通用后台深蓝模板：

- 中性深炭/近黑背景搭配高对比白字，或提供以浅色为主的用户端模式；管理端保持安静高密度。
- 主色使用低饱和蓝或青绿作为系统动作色；价格/限时信息用琥珀或暖橙单独承担 accent。
- 真实器材照片是第一视觉，不使用渐变 Hero、emoji 或模糊装饰图。
- 卡片半径控制在 8px 左右，使用清晰边界、少阴影、稳定图片比例。
- 字体采用高可读中文 sans fallback；金额、时间、库存使用 tabular numerals。
- 用户端强调“浏览 - 比较 - 选时间 - 预约”的连续性；管理端强调筛选、审批、异常状态和批量可扫读性。

### 8.4 详细实施顺序

推荐顺序固定为：

1. **6.1 设计系统与应用外壳**：token、AppShell、响应式导航、AsyncSection、AppPage。
2. **6.2 商城与资源卡**：修 query、统一卡片/图片、URL 状态。
3. **6.3 预约与订单**：BookingForm、校验、预估、409、订单移动端。
4. **6.4 管理端 IA 与 CRUD**：AdminLayout、表格/表单/弹窗标准、EquipmentManage 拆分。
5. **6.5 性能与体验打磨**：图片上传、icons/ECharts 按需、resize、a11y、移动端。
6. **6.6 回归发布**：真实联调、全量自动化、文档和发布检查。

### 8.5 可能影响现有功能的风险

1. Playwright 现有用例强依赖按钮文案、placeholder、弹窗结构和页面 URL；重构导航/表格/弹窗会破坏 selector。
2. Element Plus 深色样式通过 `!important` 和 `:deep()` 覆盖，集中化后可能出现新视觉回归。
3. `style.css` 的全局 `overflow:hidden` 与 Layout 内部滚动耦合；直接改成常规滚动会影响所有页面高度和弹层。
4. 首页分类点击已经产生 `/equipment?categoryId=...`，但目标页不消费；修复会改变用户可感知结果，属于预期行为修复。
5. 价格预估、租赁天数、订单状态派生字段与后端口径强相关，不能只按前端展示改文案。
6. 器材 `images` 是 JSON 字符串；图片组件统一解析时必须兼容空字符串、非法 JSON、数组为空和上传后的旧数据。
7. 人员公开列表接口不分页；如果新 UI 强行显示分页，会改变契约表现。
8. 上传接口当前返回 URL 并由后端关联图片；前端可以加预览，但不能假设存在删除、排序或多人头像上传契约。
9. `vue-echarts` 未使用但已安装；移除时应独立验证 lockfile 和 build。
10. 管理员 role 存在 localStorage，刷新角色需要调用现有 `/user/info`，不能为 UI 方便改变后端鉴权。

### 8.6 Phase 6.1 可安全执行的具体任务

第一阶段应只做低风险基础设施，不碰预约/管理业务逻辑：

1. 新增 `src/styles/tokens.css`，定义 neutral/primary/accent/success/warning/danger/info、surface、text、border、spacing、radius、shadow、focus ring。
2. 在 `main.js` 或样式入口引入 tokens，并将其映射到 Element Plus CSS variables；先不改业务页面结构。
3. 重构 `Layout.vue` 为响应式 AppShell：桌面主导航、管理员入口折叠、移动端 drawer、用户菜单和退出保留；所有路由路径不变。
4. 调整全局滚动策略，保证 390/768/1440 不横向溢出；为 login 增加最小可用单列断点。
5. 新增 `AppPage.vue`，先在低风险页面试点，比如 Home、Equipment、Orders；统一 padding、max width、title、toolbar。
6. 新增 `AsyncSection.vue`，只先接入 Home 和 Equipment 的列表加载/空/错误/重试；不改变 API 参数和响应。
7. 新增 `FilterChips.vue`，先替换 Equipment 分类 chips 与 Orders 状态 chips；保持事件和数据结构不变。
8. 修复 `/equipment?categoryId=` 的 query 初始化和路由 watch，使 Home 分类入口真正生效。
9. 抽出 `ResourceImage.vue` 处理 `images` JSON、主图、fallback、error、alt；先用于 Home/Equipment/EquipmentDetail，不改上传接口。
10. 保留现有 11 条 Playwright 兼容性：若文案必须变化，同阶段同步更新测试，并在报告中记录 selector 变化。

第一阶段不建议做的事情：

- 不新增购物车、支付、评价、后台用户管理页面。
- 不修改后端接口、数据库、迁移或上传目录。
- 不一次性重写 `EquipmentManage.vue`。
- 不把 mock Playwright 改名或宣传为真实集成测试。
- 不移除现有功能或路由，即使当前页面完成度较低。

## 9. 审计限制

- 本审计未运行 `npm run build`、`npm test`、`npm run test:e2e` 或任何数据库操作，以遵守只读要求；测试结论来自源码、配置与 CI 文件，不代表当前工作区已执行通过。
- 未审查 Git 历史差异，所有结论基于当前工作区文件。
- 未启动浏览器截图审计；布局结论来自 CSS、模板结构与响应式规则，Phase 6.1 执行时应补充多视口截图验证。
