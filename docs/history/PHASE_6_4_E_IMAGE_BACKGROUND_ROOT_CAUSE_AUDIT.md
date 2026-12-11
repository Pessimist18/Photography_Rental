# Phase 6.4-E：全站器材图片纯白背景根因审计

审计时间：2026-12-11  
审计范围：`/home`、`/equipment`、`/equipment/:id` 实际渲染链路及 8 件现有器材的全部在用图片变体。  
审计性质：只读审计；本文件创建前未修改业务代码、数据库、后端或图片资源。

## 1. 结论

本次残留非白色背景的根因是**图片资源自身像素**，不是器材展示容器背景。

8 个商品共 48 个在用 WebP 变体（8 商品 × 方形/4:5 × 480/960/1600）全部存在非白背景：

| 底层类型 | 实测颜色 | 出现位置 |
| --- | --- | --- |
| 暖纸色背景 | `rgb(247,246,242)` / `#F7F6F2` | 全部商品的主要背景层 |
| 暖灰色横条/扩展底 | `rgb(238,236,225)` / `#EEECE1` | 所有 4:5 变体上下区域；Canon R6 Mark II 方形主图主体外围；Godox V1 方形主图上下横条 |

边缘像素检查结果：

- 48 个文件四角均不是 `#FFFFFF`。
- 方形 1600px 主图的边缘主色不是 `#FFFFFF`。
- 所有 4:5 变体的边缘同时检测到 `#EEECE1` 与 `#F7F6F2`，即资源内部已经存在可见颜色分层。
- 所有文件均为不透明 sRGB WebP，前端无法通过容器背景让图片自身内部区域变白。

因此，**必须生成资源层白底衍生版本**；仅调整 CSS 不能达到最终验收。

## 2. 实际渲染链路

路由来源：`frontend/src/router/index.js`。

| 页面 | 路由 | 视图 | 图片组件链路 |
| --- | --- | --- | --- |
| 首页精选器材 | `/home` | `frontend/src/views/Home.vue` | `router-link.featured-card` → `.featured-media` → `ResourceImage` → `.resource-image--equipment` → `img` |
| 器材商城 | `/equipment` | `frontend/src/views/Equipment.vue` | `EquipmentCard` → `.card-media` → `ResourceImage` → `.resource-image--equipment` → `img` |
| 器材详情 | `/equipment/:id` | `frontend/src/views/EquipmentDetail.vue` | `section.gallery-panel` → `ResourceImage` → `.resource-image--equipment` → `img`；多图时另有 `.thumbnail` → `img` |

`Home.vue` 通过 `FEATURED_EQUIPMENT_IDS = [7, 6, 5, 3]` 请求精选器材。商城请求 `/api/equipment`，详情请求 `/api/equipment/:id`。真实图片字段经 `ResourceImage.vue` 解析为 `/uploads/**`，再由 Vite 代理到 Spring Boot `/uploads/**`。后端 `WebConfig` 将该路径映射到项目根 `uploads/`。前端 `src/assets/images/equipment/*.webp` 仅作为按商品 ID 的加载失败回退，也是同一批非白背景素材。

## 3. 组件与 CSS 审计

### 3.1 已经正确的前端容器层

以下容器当前计算背景均为 `#FFFFFF`，并且 `background-image: none`：

| 文件 | 规则 | 作用 |
| --- | --- | --- |
| `frontend/src/components/ResourceImage.vue` | `.resource-image--equipment { background-color: #ffffff; }` | 公共器材图片画布 |
| `frontend/src/components/EquipmentCard.vue` | `.card-media { background-color: #ffffff; }` | 商城图片外层画布 |
| `frontend/src/views/Home.vue` | `.featured-media { background-color: #ffffff; }` | 首页精选图片外层画布 |
| `frontend/src/views/EquipmentDetail.vue` | `.gallery-panel { background-color: #ffffff; }` | 详情左侧主图外层画布 |
| `frontend/src/views/EquipmentDetail.vue` | `.thumbnail { background-color: #ffffff; }` | 详情缩略图 |
| `frontend/src/views/Equipment.vue` | `.skeleton-media { background-color: #ffffff; }` | 商城加载占位 |

主图当前均为 `object-fit: contain` 和 `object-position: center center`。

### 3.2 前端仍需精准修正的点

这些不是暖色背景根因，但会影响最终商品展示质量：

1. `ResourceImage.vue` 对所有图片施加 `filter: saturate(0.72)`。器材图片会被整体降饱和，违反“保留产品原始外观和品牌标识”的要求。器材场景应取消该滤镜；摄影师、化妆师和其他非器材场景保持原状。
2. `EquipmentCard.vue` 和 `Home.vue` 悬停时将器材图片 `transform: scale(1.02)`。这会造成 2% 放大，并在 `overflow: hidden` 画布中裁掉极小边缘。虽然不是背景色根因，但与“不能裁剪、不拉伸”的展示要求冲突，应仅对器材展示画布停止缩放。
3. 详情页 `AsyncSection` 加载/错误状态下会替换主图 slot，当前没有保留一个独立可见的白色主图 stage。虽然请求期不显示图片，但为了满足“加载、失败状态均为纯白”，详情页应保留稳定的左侧白色展示区，并在其中显示加载/错误状态。

不存在同时由容器和资源造成非白背景的商品；容器层未发现伪元素、骨架屏或过渡层露出暖色的活跃规则。

## 4. 图片资源清单与白底衍生需求

业务 API 主图 URL 指向 `/uploads/equipment--{id}--*.webp`；`ResourceImage` 根据画布比例自动切换同名 `-portrait-*.webp`，并根据响应式规则加载 480/960/1600。因此每个商品必须处理 6 个文件，不能只处理首图。

| 商品 | 原始资产前缀 | 方形边缘主色 | 4:5 边缘主色 | 结论 |
| --- | --- | --- | --- | --- |
| Sony A7M4 | `uploads/equipment--1--sony-a7m4` | `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生 |
| Canon R6 Mark II | `uploads/equipment--2--canon-r6-mark-ii` | `#EEECE1` + `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生；方形图存在明显上下/外围暖灰 |
| Sony 24-70mm f2.8 GM II | `uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii` | `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生 |
| Canon RF 50mm f1.2L | `uploads/equipment--4--canon-rf-50mm-f1-2l` | `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生；产品已基本顶满画布，需谨慎保护边缘 |
| Godox V1 | `uploads/equipment--5--godox-v1` | `#EEECE1` + `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生；顶部/底部横条明显 |
| 曼富图三脚架 | `uploads/equipment--6--manfrotto-190xpro4` | `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生；三脚架细杆多，需保护细边缘 |
| DJI Mavic 3 | `uploads/equipment--7--dji-mavic-3` | `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生；机身/螺旋桨为灰色，需避免误删 |
| SD卡 128G | `uploads/equipment--8--sandisk-extreme-plus-128gb` | `#F7F6F2` | `#EEECE1` + `#F7F6F2` | 需要白底衍生 |

原始尺寸与格式：

- 方形：1600×1600、960×960、480×480。
- 4:5：1600×2000、960×1200、480×600。
- 格式：WebP，sRGB，不透明。

目视复核确认：8 组图片背景高度均匀，均适合基于边缘连通区域进行保守处理；未发现无法分割、严重模糊或必须人工替换的资源。Canon R6 Mark II 和 Godox V1 有白色/银色部件，处理时不得用全局亮度/颜色滤镜，必须限制在边缘连通背景及少量过渡边缘内。

## 5. 当前资源处理流程的问题

`scripts/sync-product-photos.mjs` 是既有图片来源：

- 输出统一 `flatten({ background: '#F7F5F0' })`。
- `resize(..., { fit: 'contain', background: '#F7F5F0' })`。
- 对整图执行 `.modulate({ saturation: 0.94 })`。

这解释了资源内部的 `#F7F6F2` 底色；4:5 `contain` 变体又引入 `#EEECE1` 横条。该流程不满足本次纯白目标。

## 6. 修复方案边界

1. 保留 `uploads/equipment--*` 现有文件不改名、不覆盖。
2. 在 `uploads/white/equipment--*` 生成独立白底衍生版本，保持原图尺寸、比例和产品主体。
3. 不修改业务 API、后端 Java、数据库和预约逻辑。
4. 前端仅在 `ResourceImage` 的展示层将已知 `/uploads/equipment--...` 展示 URL 解析到对应白底衍生资源；原 URL 仍保留在业务数据中。上传白底目录中的同名文件不存在时不能让新资源 404，因此只对已确认存在的衍生文件建立映射。
5. 前端打包回退资产也要使用白底衍生版本，避免加载失败或无图片数据时再次出现暖底。
6. 不修改 Body、Design Tokens、全局主题、Banner、作品图、头像和其他业务图片。

## 7. 审计阶段检查证据

部分代表性边缘主色覆盖率如下：

| 文件 | 边缘主色 | 主色覆盖率 |
| --- | --- | --- |
| `equipment--1--sony-a7m4-1600.webp` | `rgb(247,246,242)` | 99.6% |
| `equipment--2--canon-r6-mark-ii-1600.webp` | `rgb(238,236,225)` | 71.1% |
| `equipment--3--sony-fe-24-70mm-f2-8-gm-ii-1600.webp` | `rgb(247,246,242)` | 99.6% |
| `equipment--4--canon-rf-50mm-f1-2l-1600.webp` | `rgb(247,246,242)` | 95.8% |
| `equipment--5--godox-v1-1600.webp` | `rgb(238,236,225)` | 61.5% |
| `equipment--6--manfrotto-190xpro4-1600.webp` | `rgb(247,246,242)` | 99.6% |
| `equipment--7--dji-mavic-3-1600.webp` | `rgb(247,246,242)` | 99.6% |
| `equipment--8--sandisk-extreme-plus-128gb-1600.webp` | `rgb(247,246,242)` | 99.6% |

对应 4:5 变体的边缘同时包含约 54%-75% 的 `rgb(238,236,225)` 和约 24%-45% 的 `rgb(247,246,242)`。480/960 响应式变体的颜色与对应 1600 变体一致。

## 8. 待修复清单

### 资源层

- 8 个商品 × 6 个尺寸/比例变体 = 48 个白底衍生文件。
- 输出目录：`uploads/white/`。
- 原始文件目录：保持 `uploads/` 不动。
- 前端打包回退资产同步使用 `uploads/white/` 中的白底版本。

### 前端层

- `ResourceImage.vue`：器材场景取消降饱和；建立受控的白底资源映射；保持非器材组件行为不变。
- `EquipmentCard.vue`：保留白色 stage，停止器材图片悬停放大。
- `Home.vue`：保留白色 stage，停止精选器材图片悬停放大。
- `EquipmentDetail.vue`：确保加载、错误状态保留左侧白色展示区；缩略图画布保持白色和 `contain`。

## 9. 人工验收边界

修复后只允许“背景留白”为 `#FFFFFF`。产品本体中的白色纸盒、白色标签、银色金属圈、镜头反光、灰色无人机机身、三脚架银色部件不属于背景，不得自动改白。若边界过渡像素无法可靠判定，应保守保留原像素，不得扩大修改范围。
