# Phase 6.4-D：全站摄影器材图片展示画布纯白化修正报告

## 1. 上一次修改异常原因

重新审计后确认：Phase 6.4-C 没有修改 Body、Design Tokens、商城页面背景、首页页面背景或详情页面背景。暖色视觉残留不是遗漏的外层容器背景，而是真实商品图片自身的像素底色。

关键证据：

1. 前端图片画布 `.card-media`、`.featured-media`、`.gallery-panel`、`.resource-image--equipment` 的计算背景均为 `rgb(255, 255, 255)`。
2. `PRODUCT_IMAGE_MANIFEST.md` 明确记录当前商品图处理规则使用 paper background `#F7F5F0`。
3. 实测 8 张 1600px 商品主图四角均不是 `#FFFFFF`，部分商品为 `rgb(238, 236, 225)`，其余多为 `rgb(247, 246, 242)`。
4. 商品图片是不透明 WebP，前端无法在不修改图片、不裁切、不拉伸、不加滤镜的前提下把这些图片内部像素改成纯白。

因此，商城方形图在 4:3 画布中上下留白是前端白色，图片主体自带的横向纸色底是素材内容；首页/详情的 4:5 图基本填满画布，看到的暖色矩形来自图片自身。

## 2. 实际 DOM 层级与背景

### 器材商城

```text
router-link.equipment-card
└─ div.card-media                /* Image Stage：#FFFFFF */
   └─ div.resource-image--equipment /* Image Canvas：#FFFFFF */
      └─ img.resource-image__img     /* contain / center center */
```

### 首页精选器材

```text
router-link.featured-card
└─ div.featured-media            /* Image Stage：#FFFFFF */
   └─ div.resource-image--equipment /* Image Canvas：#FFFFFF */
      └─ img.resource-image__img     /* contain / center center */
```

### 器材详情

```text
section.gallery-panel            /* Image Stage：#FFFFFF */
└─ div.resource-image--equipment /* Image Canvas：#FFFFFF */
   └─ img.resource-image__img     /* contain / center center */
└─ button.thumbnail              /* 如有多图：#FFFFFF，contain / center center */
```

## 3. 修改文件清单

本次生产页面代码未新增改动；Phase 6.4-C 已产生的相关样式保留并重新验证：

| 文件 | 状态 |
| --- | --- |
| `frontend/src/components/ResourceImage.vue` | 保留 `resource-image--equipment` 白色画布，`object-position: center center`。 |
| `frontend/src/components/EquipmentCard.vue` | 保留 `.card-media` 为 `#FFFFFF`。 |
| `frontend/src/views/Equipment.vue` | 保留商城加载骨架 `.skeleton-media` 为 `#FFFFFF`。 |
| `frontend/src/views/EquipmentDetail.vue` | 保留 `.gallery-panel`、`.thumbnail` 为 `#FFFFFF`，主图/缩略图 `contain`。 |
| `frontend/src/views/Home.vue` | 保留 `.featured-media` 为 `#FFFFFF`，精选图 `contain`。 |
| `frontend/visual-audit/phase-6-4-d/capture.mjs` | 新增真实浏览器与像素审计脚本。 |
| `frontend/visual-audit/phase-6-4-d/screenshots/` | 新增真实项目截图与审计数据。 |
| `PHASE_6_4_D_EQUIPMENT_WHITE_IMAGE_STAGE.md` | 本报告。 |

## 4. 三页修改情况

| 页面 | 前端画布 | 说明 |
| --- | --- | --- |
| 器材商城 | 通过 | 8 个商品 stage 和内部 canvas 均为纯白；图片外围留白没有暖色容器背景。 |
| 首页精选 | 前端画布通过 | 4 个商品 stage 和内部 canvas 均为纯白；真实图片自身纸色底仍可见。 |
| 器材详情 | 前端画布通过 | 左侧完整 stage 和内部 canvas 均为纯白；加载失败与透明素材测试均为纯白。 |

## 5. CSS 实际生效情况

四个视口实测结果一致：

| 视口 | Image Stage | Image Canvas | object-fit | object-position |
| --- | --- | --- | --- | --- |
| 1440px | `rgb(255, 255, 255)` | `rgb(255, 255, 255)` | `contain` | `50% 50%` |
| 1024px | `rgb(255, 255, 255)` | `rgb(255, 255, 255)` | `contain` | `50% 50%` |
| 390px | `rgb(255, 255, 255)` | `rgb(255, 255, 255)` | `contain` | `50% 50%` |
| 375px | `rgb(255, 255, 255)` | `rgb(255, 255, 255)` | `contain` | `50% 50%` |

加载骨架 `.skeleton-media` 为 `rgb(255, 255, 255)`。

加载失败时，`.gallery-panel` 和 `.resource-image--equipment` 保持 `rgb(255, 255, 255)`，前端回退素材正常加载。

用现有商品图派生的 2:1 透明背景测试素材拦截真实上传 URL 后，四个视口的 stage 四角均为 `rgb(255, 255, 255)`。该测试只作用于浏览器网络响应，未修改商品数据、上传文件或数据库。

## 6. CSS 优先级冲突

未发现冲突。

- `.card-media`、`.featured-media`、`.gallery-panel`、`.resource-image--equipment` 均无背景图。
- 计算样式都是 `background-color: rgb(255, 255, 255)`、`background-image: none`。
- 没有使用 `!important`。

## 7. 修改前后背景对照

| 区域 | Phase 6.4-C 前 | 当前 |
| --- | --- | --- |
| 商城商品图片 stage | `var(--color-surface-deep)` / `#e9e5dc` | `#FFFFFF` |
| 首页精选图片 stage | `var(--color-surface-deep)` | `#FFFFFF` |
| 详情主图 stage | `var(--color-surface-deep)` | `#FFFFFF` |
| 公共器材图片 canvas | `var(--color-surface-deep)` | `#FFFFFF` |
| Body / 页面背景 | `rgb(242, 240, 234)` | 未修改，仍为 `rgb(242, 240, 234)` |
| 商品卡片信息区 | `var(--color-paper)` | 未修改 |

## 8. 图片资源问题记录

真实主图四角颜色如下：

| 商品 | 图片 | 四角颜色 |
| --- | --- | --- |
| Sony A7M4 | `equipment--1--sony-a7m4-1600.webp` | `rgb(247, 246, 242)` |
| Canon R6 Mark II | `equipment--2--canon-r6-mark-ii-1600.webp` | `rgb(238, 236, 225)` |
| Sony 24-70mm f2.8 GM II | `equipment--3--sony-fe-24-70mm-f2-8-gm-ii-1600.webp` | `rgb(247, 246, 242)` |
| Canon RF 50mm f1.2L | `equipment--4--canon-rf-50mm-f1-2l-1600.webp` | `rgb(247, 246, 240/242)` |
| Godox V1 | `equipment--5--godox-v1-1600.webp` | `rgb(238, 236, 223/225)` |
| Manfrotto 三脚架 | `equipment--6--manfrotto-190xpro4-1600.webp` | `rgb(247, 246, 242)` |
| DJI Mavic 3 | `equipment--7--dji-mavic-3-1600.webp` | `rgb(247, 246, 242)` |
| SanDisk SD 卡 | `equipment--8--sandisk-extreme-plus-128gb-1600.webp` | `rgb(247, 246, 242)` |

`PRODUCT_IMAGE_MANIFEST.md` 记录这些图在生成时使用了 `#F7F5F0` paper background。因此这是 A 类素材问题，不是 B 类容器问题。

## 9. 截图

### 桌面端 1440px

![器材商城](frontend/visual-audit/phase-6-4-d/screenshots/equipment-white-background.png)

![首页精选器材](frontend/visual-audit/phase-6-4-d/screenshots/home-featured-equipment-white-background.png)

![器材详情](frontend/visual-audit/phase-6-4-d/screenshots/equipment-detail-white-background.png)

![透明素材画布验证](frontend/visual-audit/phase-6-4-d/screenshots/detail-transparent-fixture-desktop-1440.png)

![加载失败](frontend/visual-audit/phase-6-4-d/screenshots/detail-load-failure-desktop-1440.png)

### 移动端 390px

![移动端器材商城](frontend/visual-audit/phase-6-4-d/screenshots/equipment-390.png)

![移动端首页精选器材](frontend/visual-audit/phase-6-4-d/screenshots/home-featured-390.png)

![移动端器材详情](frontend/visual-audit/phase-6-4-d/screenshots/equipment-detail-390.png)

![移动端透明素材画布验证](frontend/visual-audit/phase-6-4-d/screenshots/detail-transparent-fixture-mobile-390.png)

![移动端加载失败](frontend/visual-audit/phase-6-4-d/screenshots/detail-load-failure-mobile-390.png)

## 10. 响应式测试

| 视口 | 结果 |
| --- | --- |
| 1440px | 商城、首页精选、详情 stage/canvas 白色；透明素材四角白色。 |
| 1024px | 商城、首页精选、详情 stage/canvas 白色；透明素材四角白色。 |
| 390px | 商城、首页精选、详情 stage/canvas 白色；透明素材四角白色。 |
| 375px | 商城、首页精选、详情 stage/canvas 白色；透明素材四角白色。 |

## 11. 回归与自动化测试

### 前端单元测试

命令：`npm run test`

结果：8 passed，0 failed。

### 真实浏览器回归

脚本：`node ./visual-audit/phase-6-4-d/capture.mjs`

| 项目 | 结果 |
| --- | --- |
| 器材筛选 | 8 件筛选后为 2 件，重置后恢复 8 件。 |
| 器材排序 | `price-asc` 后首件为 SanDisk SD 卡，¥10/天。 |
| 分页 | 当前数据只有 1 页，分页控件按设计隐藏；未伪造数据。 |
| 器材详情 | 标题、预约表单、日期输入、数量、立即预约按钮均存在。 |
| 首页精选 | 4 个商品卡片存在。 |
| 摄影师作品集 | 2 张图片正常；页面中没有 `.resource-image--equipment`，器材样式未影响。 |
| 加载失败 | 详情 stage/canvas 均为白色，前端回退素材可用。 |

## 12. 生产构建

命令：`npm run build`

结果：成功，`vite v8.2.1`，`2404 modules transformed`，构建耗时 `1.05s`。

存在既有的 chunk size 超过 `500 kB` 警告；本次未升级依赖或修改构建配置。

## 13. 遗留问题与验收结论

前端图片展示画布已经达到纯白要求；但按“完整页面渲染区域包含图片自身像素”的最严格口径，三个页面尚未全部通过，原因是所有真实商品图自身仍带 `#F7F5F0` 或 `#EEECE1` 纸色底。

按任务禁令，本次未修改图片文件，也未通过滤镜、遮罩或裁切强行改白。要彻底消除视觉暖色，需要另行批准素材方案：将商品图处理管线从 paper background `#F7F5F0` 改为纯白 `#FFFFFF`，重新生成 8 张主图、8 张 4:5 变体及响应式 WebP，并刷新上传缓存。前端画布样式已就绪，图片替换后无需再改 CSS。
