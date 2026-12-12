# Phase 6.4：器材图片纯白背景改造（C/D/E 四轮合并）

> 本文合并原先分散的四份报告：`_C_EQUIPMENT_IMAGE_BACKGROUND`、`_D_EQUIPMENT_WHITE_IMAGE_STAGE`、
> `_E_IMAGE_BACKGROUND_ROOT_CAUSE_AUDIT`、`_E_IMAGE_BACKGROUND_REMEDIATION`。
> 合并原因：四份是同一问题的连续四轮迭代，保留单一结论文档更可读。

## 1. 问题

器材图片在首页精选、器材商城、器材详情三处的展示区域呈现暖纸色，与"纯白产品图展示"的设计目标不符。

## 2. 排查过程与两个错误假设

### 第一轮（6.4-C）：以为是容器背景

把图片外层的 stage / canvas 背景从 `var(--color-surface-deep)`（`#e9e5dc`）统一改为 `#FFFFFF`，并把器材图设为 `object-fit: contain` + `center center`。

涉及位置：`ResourceImage`、`EquipmentCard`、`Equipment`（加载骨架）、`EquipmentDetail`（主图面板与缩略图）、`Home`（精选区）、`admin/EquipmentManage`（表格缩略图）。

**结果：改了之后暖色还在。**说明假设错了。

### 第二轮（6.4-D）：定位到图片自身像素

用真实浏览器取计算样式后确认：`.card-media`、`.featured-media`、`.gallery-panel`、`.resource-image--equipment` 计算背景**已经是** `rgb(255,255,255)`，且 `background-image: none`、无 `!important` 冲突。

同时实测 8 张 1600px 商品主图四角均非纯白：多数为 `rgb(247,246,242)`，Canon R6 Mark II 与 Godox V1 为 `rgb(238,236,225)`。

**结论：暖色来自图片本身的不透明像素，不是容器。**前端在不改图片、不裁切、不加滤镜的前提下无法把图片内部涂白。

## 3. 根因

`scripts/sync-product-photos.mjs` 是图片的唯一来源，其处理管线写死了暖纸色：

- `flatten({ background: '#F7F5F0' })` —— 透明区域压成暖纸色
- `resize(..., { fit: 'contain', background: '#F7F5F0' })` —— 4:5 变体的留白也是暖纸色
- `.modulate({ saturation: 0.94 })` —— 整图降饱和（副作用：偏离产品原始外观）

这解释了资源内部的 `#F7F6F2` 底色，以及 4:5 变体上下区域的 `#EEECE1` 横条。

8 个商品 × 6 个变体（方形 480/960/1600 + 4:5 480/960/1600）= **48 个文件全部受影响**。

## 4. 最终方案

### 4.1 资源层：生成白底衍生版本（不改原图）

新增 `scripts/normalize-equipment-white-backgrounds.mjs`：

1. 从边缘识别低色差暖纸/暖灰背景，做边缘连通区域扩散
2. 允许少量低色差过渡像素作为连通桥（解决上下横条交界被截断）
3. 两个已知背景主色 `rgb(247,246,242)`、`rgb(238,236,225)` 直接转 `#FFFFFF`
4. 仅在背景连通区外扩最多两层过渡环，按与背景距离渐变，减少锯齿硬边
5. **不用全局亮度/对比度/滤镜**——产品内部的白色反光碗、银色卡口、灰色机身不参与改写
6. 保持原尺寸、原比例、原构图，不裁剪、不拉伸
7. WebP lossless 输出

产物落在 `uploads/white/`，与 `uploads/` 下的原图同名同结构：

```
uploads/equipment--{id}--{slug}-{size}.webp          → 原图（保留不动）
uploads/white/equipment--{id}--{slug}-{size}.webp    → 白底衍生（前端展示用）
```

每个商品 6 个变体：`-480/-960/-1600` 与 `-portrait-480/-960/-1600`。

### 4.2 前端层：受控映射，业务数据不动

`frontend/src/utils/equipmentImages.js` 提供两个函数：

- `toWhiteEquipmentImage(url, portrait)` —— 把 `/uploads/equipment--N--x-1600.webp` 解析到 `/uploads/white/...`
- `buildWhiteEquipmentSources(url)` —— 生成 480/960/1600 的 `srcset`

**只对已确认存在的衍生文件建立映射，避免 404。**数据库里存的仍是原图 URL，后端、API、预约逻辑均未改动。

同时修正两处越界行为：

- 器材场景取消 `filter: saturate(0.72)` 降饱和（保留产品原始外观与品牌色）
- 停止器材图悬停 `transform: scale(1.02)`（避免在 `overflow: hidden` 画布里裁掉边缘）

## 5. 验收结果

| 项目 | 结果 |
|---|---|
| 原图 | 48/48 保留，未覆盖、未改名 |
| 白底衍生 | 48/48 生成，四角 `rgb(255,255,255)`，可确认背景边缘为纯白 |
| 三页画布 | 首页精选 / 器材商城 / 器材详情 stage 与 canvas 均为 `rgb(255,255,255)` |
| 响应式 | 1440 / 1024 / 390 / 375 四个视口一致 |
| 加载失败 | 画布保持纯白，回退素材正常 |
| 透明素材测试 | 用 2:1 透明底 fixture 拦截网络响应，四角均为纯白 |
| 页面外围 | Body 背景 `rgb(242,240,234)`、Design Tokens、卡片信息区均未改动 |
| 前端单测 | 8 passed / 0 failed |
| 生产构建 | 成功，2404 modules，约 1.05s（存在既有的 >500KB chunk 警告，与本改造无关） |

目视复核了 Canon R6 Mark II、Godox V1、Manfrotto 三脚架、DJI Mavic 3、Canon RF 50mm 的方形与 4:5 版本，产品边缘、白色反光碗、银色卡口、三脚架细杆、灰色机身均保留完好。

## 6. 已知边界与遗留

1. `uploads/white/` 的 48 个文件受 `.gitignore` 中 `uploads/*` 规则影响，**不会进入 Git 提交**，仅存在于本机运行目录供后端静态服务读取。发布时需确认这些文件随仓库或部署包一起分发，否则 clone 后器材图会回退到暖底原图。
2. 详情页缩略图逻辑已实现，但当前每个器材只有一张图，因此缩略图未实际渲染，白色画布与 `contain` 规则待多图数据出现后生效。
3. 白底化仅处理"背景连通区域"，产品本体中的白色纸盒、银色金属、镜头反光、灰色机身按设计保留。若后续引入背景与产品同色、或背景高度不均的新素材，需人工复核该脚本的连通判断。
