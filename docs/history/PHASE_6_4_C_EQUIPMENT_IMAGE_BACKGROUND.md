# Phase 6.4-C：摄影器材图片展示区域纯白背景统一优化报告

## 1. 修改文件清单

| 文件 | 修改内容 |
| --- | --- |
| `frontend/src/components/ResourceImage.vue` | 为 `variant="equipment"` 增加 `resource-image--equipment` 类；器材图片画布使用纯白背景，图片补充水平垂直居中。 |
| `frontend/src/components/EquipmentCard.vue` | 商品卡媒体容器从 `var(--color-surface-deep)` 改为 `#FFFFFF`。 |
| `frontend/src/views/Equipment.vue` | 商城加载骨架中的商品图占位从 `var(--color-surface-deep)` 改为 `#FFFFFF`。 |
| `frontend/src/views/EquipmentDetail.vue` | 主图画布、外层面板和缩略图按钮改为 `#FFFFFF`；主图与缩略图使用 `object-fit: contain`，并设置居中。 |
| `frontend/src/views/Home.vue` | 首页精选器材媒体容器改为 `#FFFFFF`，精选图显式使用 `contain`。 |
| `frontend/src/views/admin/EquipmentManage.vue` | 后台器材管理表格缩略图容器改为 `#FFFFFF`，缩略图从 `cover` 改为 `contain` 并居中。 |
| `frontend/visual-audit/phase-6-4-c/capture.mjs` | 新增本次验收脚本，记录计算样式与像素检查结果。 |

## 2. 图片容器背景变化

| 位置 | 原背景 | 修改后 |
| --- | --- | --- |
| 公共器材图片画布 | `var(--color-surface-deep)` / `#e9e5dc` | `#FFFFFF` |
| 器材商城商品卡媒体区 | `var(--color-surface-deep)` | `#FFFFFF` |
| 商城加载骨架媒体区 | `var(--color-surface-deep)` | `#FFFFFF` |
| 器材详情主图面板 | `var(--color-surface-deep)` | `#FFFFFF` |
| 器材详情缩略图 | `var(--color-surface-deep)` | `#FFFFFF` |
| 首页精选器材媒体区 | `var(--color-surface-deep)` | `#FFFFFF` |
| 后台器材管理缩略图 | `var(--color-surface-secondary)` | `#FFFFFF` |

## 3. 涉及页面与组件

- 器材商城 `/equipment`：`EquipmentCard` + `ResourceImage`。
- 器材详情 `/equipment/:id`：主图 `ResourceImage`、缩略图按钮。
- 首页 `/home`：精选器材卡片 + `ResourceImage`。
- 后台器材管理：表格商品缩略图。

## 4. 公共图片组件复用

已复用 `ResourceImage.vue`，并通过 `variant === 'equipment'` 限定白色背景。摄影师、化妆师及 generic 场景不会命中 `resource-image--equipment` 类；`Home.vue` 中 Banner、作品图、服务图也未修改。

## 5. 展示规则验证

- 器材商品图统一保持 `object-fit: contain`。
- 图片 `object-position` 为 `center center`。
- 商品卡继续使用原有 `4 / 3` 比例；详情主图与首页精选继续使用原有 `4 / 5` 比例。
- 商城加载骨架媒体区为纯白。
- 加载失败时 `ResourceImage` 回退素材期间，容器计算背景仍为 `rgb(255, 255, 255)`。
- 使用由现有真实商品素材派生的 2:1 透明背景测试素材拦截网络响应验证：宽幅图上下留白四角均为 `rgb(255, 255, 255)`。未修改数据库、API 或真实商品数据。

## 6. 桌面端验收截图

![桌面端器材商城](frontend/visual-audit/phase-6-4-c/screenshots/desktop-1440-shop.png)

![桌面端器材详情](frontend/visual-audit/phase-6-4-c/screenshots/desktop-1440-detail.png)

![桌面端首页精选](frontend/visual-audit/phase-6-4-c/screenshots/desktop-1440-home.png)

![桌面端宽幅透明素材](frontend/visual-audit/phase-6-4-c/screenshots/desktop-1440-detail-wide-transparent-fixture.png)

![桌面端加载失败](frontend/visual-audit/phase-6-4-c/screenshots/desktop-1440-detail-load-failure.png)

## 7. 移动端验收截图

![移动端器材商城](frontend/visual-audit/phase-6-4-c/screenshots/mobile-390-shop.png)

![移动端器材详情](frontend/visual-audit/phase-6-4-c/screenshots/mobile-390-detail.png)

![移动端首页精选](frontend/visual-audit/phase-6-4-c/screenshots/mobile-390-home.png)

![移动端宽幅透明素材](frontend/visual-audit/phase-6-4-c/screenshots/mobile-390-detail-wide-transparent-fixture.png)

![移动端加载失败](frontend/visual-audit/phase-6-4-c/screenshots/mobile-390-detail-load-failure.png)

截图尺寸：桌面 `1440 x 1000`，移动 `390 x 844`。

## 8. 生产构建

命令：`npm run build`

结果：成功，`vite v8.2.1`，`2404 modules transformed`，构建耗时 `1.02s`。

说明：构建输出已有 chunk size 超过 `500 kB` 的警告；本次未升级依赖，也未调整构建配置。

## 9. 影响范围

- 全站 Body 背景和 Design Tokens 未修改。
- 页面外层、卡片信息区、边框、品牌、名称、型号、价格、押金、库存和租赁表单未修改。
- 图片文件未修改。
- 摄影师作品集、首页 Banner、摄影作品、用户头像、普通文章配图不受影响。
- 当前真实数据中的器材图均只有一张图片，因此详情页缩略图未实际渲染；缩略图的白色背景与 `contain` 样式已实现并纳入后续多图场景。
