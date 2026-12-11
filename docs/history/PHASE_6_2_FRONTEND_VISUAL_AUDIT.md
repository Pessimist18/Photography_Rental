# Phase 6.2 — 前端视觉审计报告

审计日期：2026-12-10  
分支：`main`  
基线：执行前的当前工作区（Phase 5 + Phase 6.1 遗留未提交修改全部保留，未执行 reset / clean / checkout / stash）。  
审计方式：只读源码检查，覆盖 `frontend/src/router/index.js`、全部 16 个 Vue 视图、2 个共享组件、全局样式与 E2E 选择器。

## 1. 完整路由清单（18 条实际路由）

| 路由路径 | 页面组件 | 页面类型 | 布局 | 视觉状态 | 主要问题 | 整改状态 |
|---|---|---|---|---|---|---|
| `/login` | `views/Login.vue` | 登录/注册 | 无 AppShell | 新主题 | 无重大问题 | 已整改（6.1） |
| `/home` | `views/Home.vue` | 首页 | AppShell | 新主题 | 热门器材图片 fallback 为纯渐变；缺统一图片组件 | 待整改 |
| `/equipment` | `views/Equipment.vue` | 列表 | AppShell | 新主题 | 图片/价格/状态样式为页内实现，未复用共享组件 | 待整改 |
| `/equipment/:id` | `views/EquipmentDetail.vue` | 详情+预约 | AppShell | 旧主题 | 白色正文、深色卡片、`#f59e0b` 价格、`#3b82f6` 按钮、emoji 占位 | 待整改（重点） |
| `/photographers` | `views/PersonnelList.vue` | 列表 | AppShell | 混合 | 卡片已是浅色，但未接 AppPage/AsyncSection；无错误态；图标兜底 | 待整改 |
| `/photographers/:id` | `views/PersonnelDetail.vue` | 详情+预约 | AppShell | 旧主题 | 白色正文、`#60a5fa` 眉题、深蓝 `#111c31` 信息块、`#fbbf24` 估价、深色输入框 | 待整改（重点） |
| `/makeup-artists` | `views/PersonnelList.vue` | 列表 | AppShell | 混合 | 同摄影师列表 | 待整改 |
| `/makeup-artists/:id` | `views/PersonnelDetail.vue` | 详情+预约 | AppShell | 旧主题 | 同摄影师详情 | 待整改（重点） |
| `/orders` | `views/Orders.vue` | 订单列表 | AppShell | 新主题 | 无页面级错误态；金额/状态为页内实现 | 待整改 |
| `/orders/:id` | `views/OrderDetail.vue` | 订单详情 | AppShell | 旧主题 | 白色正文、`rgba(15,23,42)` 深蓝描述表与明细表、`#f8fafc` 金额 | 待整改（重点） |
| `/admin` | `views/admin/Dashboard.vue` | 管理看板 | AppShell | 混合 | 表格已浅色，但统计/快捷入口仍用 emoji 与蓝绿紫琥珀旧色背景 | 待整改 |
| `/admin/equipment` | `views/admin/EquipmentManage.vue` | 管理表格+弹窗 | AppShell | 旧主题 | `rgba(15,23,42)` 深灰表头/行、`#111c32` 深蓝弹窗、白色正文 | 待整改（重点） |
| `/admin/categories` | `views/admin/CategoryManage.vue` | 管理表格+弹窗 | AppShell | 旧主题 | 白色 `h1`、深灰表格、`#111c32` 弹窗 | 待整改 |
| `/admin/photographers` | `views/admin/PersonnelManage.vue` | 管理表格+弹窗 | AppShell | 旧主题 | 白色正文、`#60a5fa` 眉题、深灰表格、`#111c31` 弹窗与深色输入框 | 待整改 |
| `/admin/makeup-artists` | `views/admin/PersonnelManage.vue` | 管理表格+弹窗 | AppShell | 旧主题 | 同摄影师管理 | 待整改 |
| `/admin/orders` | `views/admin/OrderManage.vue` | 管理表格 | AppShell | 旧主题 | 深色筛选 chips、深灰表格、白色操作文字 | 待整改 |
| `/admin/orders/:id` | `views/OrderDetail.vue` | 订单详情 | AppShell | 旧主题 | 同用户订单详情 | 待整改（重点） |
| `/admin/charts` | `views/admin/Charts.vue` | 图表 | AppShell | 旧主题 | 深色卡片、`rgba(15,23,42)` 表格、白色 ECharts 文本、`#3b82f6` 系列色 | 待整改 |
| `/admin/maintenance` | `views/admin/MaintenanceManage.vue` | 管理表格+弹窗 | AppShell | 旧主题 | 深色筛选 chips、深灰表格 | 待整改 |

路由守卫、路由名称、权限 meta（`requiresAuth` / `requiresAdmin` / `adminOrder` / `resourceType`）全部保持不变。

## 2. 旧版样式残留清单

| 文件 | 残留 |
|---|---|
| `EquipmentDetail.vue` | `.detail-card` 半透明白卡片、`color:#fff` 全套文字、`#f59e0b` 价格、`#3b82f6` 主按钮、emoji 大占位 |
| `PersonnelDetail.vue` | 半透明白面板、`#60a5fa` 眉题、`#fff` 标题、`#111c31` fact 块、`rgba(16,185,129)` 状态、`#fbbf24` 估价、深色输入框覆盖 |
| `OrderDetail.vue` | 半透明白卡片、`#fff` 正文、`rgba(15,23,42)` descriptions/表格覆盖、`#f8fafc` 金额 |
| `admin/EquipmentManage.vue` | `rgba(15,23,42)` 表头/单元格、`rgba(255,255,255,*)` 文字、`#111c32` dialog、`#111c32` messagebox 覆盖 |
| `admin/CategoryManage.vue` | `#fff` h1、`rgba(15,23,42)` 表格、`#111c32` dialog、白色表单文字 |
| `admin/PersonnelManage.vue` | `#60a5fa` 眉题、`#fff` 标题、深灰表格、`#111c31` dialog、深色输入框覆盖 |
| `admin/OrderManage.vue` | `rgba(255,255,255,*)` 筛选 chips、`#3b82f6` active、深灰表格、`rgba(255,255,255,0.3)` 空操作 |
| `admin/Charts.vue` | `.dark-card` / `.dark-table` 全套深色覆盖、白色 tooltip、`#3b82f6` 图表系列色 |
| `admin/MaintenanceManage.vue` | 深色 chips、`rgba(15,23,42)` 表格、`rgba(255,255,255,0.3)` 文字 |
| `admin/Dashboard.vue` | emoji 图标 + `rgba(59,130,246/34,197,94/168,85,247/245,158,11)` 旧色背景 |

## 3. 图片加载与占位问题

1. `getImageUrl()` 在 Home / Equipment / EquipmentDetail / 两个人员页面重复实现，行为一致但无共享兜底策略。
2. 器材图片缺省时显示纯渐变色块或 emoji（`📷`），人员缺省时显示相机/魔杖图标，无统一优雅占位。
3. `el-image` 无 loading 骨架，失败后依赖各自页内 fallback，视觉不一致。
4. 后台 EquipmentManage 缩略图缺省时显示 Picture 图标，与用户端不一致。

处理方案：新增共享 `ResourceImage.vue`（解析 images JSON/URL、loading 骨架、错误 fallback、可配置占位类型 equipment / person / generic），替换以上全部散落实现。不修改上传接口与图片字段。

## 4. 重复 CSS 与组件问题

1. 状态筛选 chips 在 Orders / OrderManage / MaintenanceManage 三处重复。
2. 表格浅色主题覆盖在 Orders / Dashboard 已有，其余管理页为旧深色版本，需统一到共享表格样式。
3. 价格展示在 5 处重复且字号/颜色写死，需 PriceDisplay 统一。
4. 状态标签映射（订单 / 器材 / 人员 / 维保）分散在 6 个文件，需 StatusTag 统一。
5. 管理页 toolbar/table/dialog 样式各页重复，需共享管理样式层。

## 5. Element Plus 主题覆盖情况

`tokens.css` 已将 primary/success/warning/danger/info、背景、文字、边框、圆角、阴影、字体映射到 Element Plus 变量；未映射的旧页面通过 `:deep()` 强行覆盖为深色。整改方式是删除这些覆盖，让组件回归 token 映射的浅色主题，弹窗/消息框由 token 自动获得浅色表面。

## 6. 整改优先级

1. **P0**：EquipmentDetail、PersonnelDetail、OrderDetail（用户端核心流程，白字/深蓝面板不可读）。
2. **P0**：EquipmentManage、CategoryManage、PersonnelManage、OrderManage、Charts、MaintenanceManage（后台全量旧深色）。
3. **P1**：共享组件（ResourceImage、PriceDisplay、StatusTag、SectionHeader）与共享管理样式。
4. **P1**：Dashboard 图标现代化、PersonnelList/Orders 接入共享组件与错误态。
5. **P2**：Home / Equipment 图片组件替换与微调（已有新主题基础）。

## 7. 预计修改文件清单

新增：`components/ResourceImage.vue`、`components/PriceDisplay.vue`、`components/StatusTag.vue`、`components/SectionHeader.vue`、`styles/admin.css`（管理页共享样式）。

修改：`views/Home.vue`、`views/Equipment.vue`、`views/EquipmentDetail.vue`、`views/PersonnelList.vue`、`views/PersonnelDetail.vue`、`views/Orders.vue`、`views/OrderDetail.vue`、`views/admin/Dashboard.vue`、`views/admin/EquipmentManage.vue`、`views/admin/CategoryManage.vue`、`views/admin/PersonnelManage.vue`、`views/admin/OrderManage.vue`、`views/admin/Charts.vue`、`views/admin/MaintenanceManage.vue`。

不修改：路由、API 层、store、utils/orderRules、E2E 断言、后端、数据库。

## 8. 可能影响现有功能的风险

1. E2E 强依赖按钮文案与 heading（`立即预约`、`ORD-…`、`用户信息`、`下单应付（含押金）`、`订单明细`、`资源名称（下单快照）`、admin testids、`¥120/天`、`库存：3`、`4/4`），重构模板时必须逐字保留这些文本与结构。
2. 价格必须保持文本形态 `¥120/天`（PriceDisplay 输出需为连续文本）。
3. `equipment.images` 是 JSON 字符串，解析需兼容空串/非法 JSON/数组空。
4. Charts 的 ECharts 数据与逻辑不变，只改配色与文本色。
5. 管理页弹窗 testid 与 dialog title（`调整库存容量`、`保存库存`）保持不变。
