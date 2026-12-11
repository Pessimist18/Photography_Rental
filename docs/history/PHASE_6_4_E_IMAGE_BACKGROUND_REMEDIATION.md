# Phase 6.4-E：全站器材图片纯白背景整改交付

整改结果：已通过。三个目标页面中的器材图片展示画布均使用纯白 `#FFFFFF`；页面外围暖纸色体系保持不变。真实浏览器像素审计、响应式检查、回归检查、自动化测试和生产构建均已执行。

## 1. 根因结论

详细证据见 [PHASE_6_4_E_IMAGE_BACKGROUND_ROOT_CAUSE_AUDIT.md](PHASE_6_4_E_IMAGE_BACKGROUND_ROOT_CAUSE_AUDIT.md)。

- 8 个商品共 48 个在用 WebP 变体全部自带非白背景。
- 方形图背景主色为 `rgb(247,246,242)`。
- 4:5 变体及 Canon R6 Mark II、Godox V1 方形图还含有 `rgb(238,236,225)` 暖灰横条或外围底色。
- 前端器材画布在整改前已经是白色，因此不存在“容器与图片同时导致暖底”的商品。
- 既有处理脚本把输出统一 flatten/resize 到 `#F7F5F0`，并对整图降饱和，这是资源层根因。

## 2. 图片资源白底规范化

新增独立处理脚本：[normalize-equipment-white-backgrounds.mjs](scripts/normalize-equipment-white-backgrounds.mjs)。

处理方式：

1. 从图片边缘识别低色差的暖纸/暖灰背景，并进行边缘连通扩散。
2. 允许少量低色差过渡像素作为连通桥，解决上下横条交界处被截断的问题。
3. 两个已知背景主色 `rgb(247,246,242)` 与 `rgb(238,236,225)` 直接转换为 `#FFFFFF`。
4. 仅在背景连通区域外扩最多两层过渡环，并按与背景距离渐变，减少锯齿和硬边。
5. 不使用全局亮度、对比度、色彩滤镜；产品内部银色、白色、灰色部件不参与背景改写。
6. 保持原尺寸、原比例、原构图，不裁剪、不拉伸、不放大。
7. 使用 WebP lossless 输出，减少编码损失。

原始文件与衍生文件对应关系：

| 原始保留路径前缀 | 白底衍生路径前缀 |
| --- | --- |
| `uploads/equipment--1--sony-a7m4` | `uploads/white/equipment--1--sony-a7m4` |
| `uploads/equipment--2--canon-r6-mark-ii` | `uploads/white/equipment--2--canon-r6-mark-ii` |
| `uploads/equipment--3--sony-fe-24-70mm-f2-8-gm-ii` | `uploads/white/equipment--3--sony-fe-24-70mm-f2-8-gm-ii` |
| `uploads/equipment--4--canon-rf-50mm-f1-2l` | `uploads/white/equipment--4--canon-rf-50mm-f1-2l` |
| `uploads/equipment--5--godox-v1` | `uploads/white/equipment--5--godox-v1` |
| `uploads/equipment--6--manfrotto-190xpro4` | `uploads/white/equipment--6--manfrotto-190xpro4` |
| `uploads/equipment--7--dji-mavic-3` | `uploads/white/equipment--7--dji-mavic-3` |
| `uploads/equipment--8--sandisk-extreme-plus-128gb` | `uploads/white/equipment--8--sandisk-extreme-plus-128gb` |

每个前缀包含：

- 方形：`-1600.webp`、`-960.webp`、`-480.webp`。
- 4:5：`-portrait-1600.webp`、`-portrait-960.webp`、`-portrait-480.webp`。

资源验收：

- 原始文件 48 个：全部保留，未覆盖。
- 白底衍生文件 48 个：全部生成。
- 衍生图 48/48 四角为 `rgb(255,255,255)`。
- 衍生图 48/48 的可确认背景边缘为 `rgb(255,255,255)`。
- 资源检查明细：[image-resource-validation.json](frontend/visual-audit/phase-6-4-e/image-resource-validation.json)。
- 目视复核了 Canon R6 Mark II、Godox V1、Manfrotto 三脚架、DJI Mavic 3、Canon RF 50mm 的方形与 4:5 版本；产品边缘、白色反光碗、银色卡口、三脚架细杆、灰色机身均保留。

`uploads/white/` 当前受项目既有 `uploads/*` ignore 规则影响，不会进入 Git 提交；文件已在本机运行目录中供后端静态服务读取。按本次边界未修改 `.gitignore`。

## 3. 前端展示画布修复

### 修改文件

| 文件 | 修改内容 |
| --- | --- |
| [frontend/src/utils/equipmentImages.js](frontend/src/utils/equipmentImages.js) | 新增受控映射：业务 URL `/uploads/equipment--...` 展示时解析为 `/uploads/white/equipment--...`，并构建响应式 srcset。 |
| [frontend/src/components/ResourceImage.vue](frontend/src/components/ResourceImage.vue) | 器材场景使用白底映射；公共画布保持 `#FFFFFF`；取消器材图整体降饱和；白底回退也失败时隐藏碎图图标，保证失败态仍是纯白画布。 |
| [frontend/src/assets/images/index.js](frontend/src/assets/images/index.js) | 器材回退资源改为上传目录白底版本；不再打包原始非白器材图。摄影师、化妆师、首页 Banner 和作品图逻辑不变。 |
| [frontend/src/components/EquipmentCard.vue](frontend/src/components/EquipmentCard.vue) | 商城媒体区保持 `#FFFFFF`，取消 1.02 悬停放大，避免画布内裁切产品边缘。 |
| [frontend/src/views/Home.vue](frontend/src/views/Home.vue) | 首页精选媒体区保持 `#FFFFFF`，取消 1.02 悬停放大。 |
| [frontend/src/views/EquipmentDetail.vue](frontend/src/views/EquipmentDetail.vue) | 左侧画廊从加载/错误期开始就是稳定白色区域；主图 4:5、`contain`、居中；缩略图使用白底衍生图、`contain`、居中，取消灰度滤镜。 |
| [frontend/src/views/admin/EquipmentManage.vue](frontend/src/views/admin/EquipmentManage.vue) | 后台器材缩略图同步白底映射并取消降饱和，避免全站其他器材展示入口残留旧素材。 |

展示规则：

- 商城：`.card-media` → `.resource-image--equipment` → `img`，4:3、`contain`、`center center`。
- 首页：`.featured-media` → `.resource-image--equipment` → `img`，4:5、`contain`、`center center`。
- 详情：`.gallery-panel` → `.resource-image--equipment` → `img`，4:5、`contain`、`center center`。
- 全站 Body 仍为 `--color-bg` / `rgb(242,240,234)`，未修改 Design Tokens、墨色文字体系或页面外层背景。

业务 API 与数据库未修改。真实 API 仍返回原始 URL，例如 Sony A7M4 为 `/uploads/equipment--1--sony-a7m4-1600.webp?v=20261210-195058`；仅展示层解析到同名白底衍生文件。

## 4. 真实浏览器验证

验证脚本：[capture.mjs](frontend/visual-audit/phase-6-4-e/capture.mjs)  
验证数据：[capture-summary.json](frontend/visual-audit/phase-6-4-e/capture-summary.json)  
运行项目：Spring Boot `http://127.0.0.1:8080` + Vite `http://127.0.0.1:5173`。

### 三页交付截图

| 页面 | 截图 |
| --- | --- |
| 器材商城 | ![equipment-white-stage](frontend/visual-audit/phase-6-4-e/screenshots/equipment-white-stage.png) |
| 首页精选器材 | ![home-featured-white-stage](frontend/visual-audit/phase-6-4-e/screenshots/home-featured-white-stage.png) |
| Sony A7M4 详情 | ![equipment-detail-white-stage](frontend/visual-audit/phase-6-4-e/screenshots/equipment-detail-white-stage.png) |

截图文件直接位于：

- `frontend/visual-audit/phase-6-4-e/screenshots/equipment-white-stage.png`
- `frontend/visual-audit/phase-6-4-e/screenshots/home-featured-white-stage.png`
- `frontend/visual-audit/phase-6-4-e/screenshots/equipment-detail-white-stage.png`

### 响应式结果

| 视口 | 商城 8 件 | 首页 4 件 | Sony 详情 | 结论 |
| --- | --- | --- | --- | --- |
| 1440px | 通过 | 通过 | 通过 | 13 个画布背景点全部纯白 |
| 1024px | 通过 | 通过 | 通过 | 13 个画布背景点全部纯白 |
| 390px | 通过 | 通过 | 通过 | 13 个画布背景点全部纯白 |
| 375px | 通过 | 通过 | 通过 | 13 个画布背景点全部纯白 |

每个视口检查 13 个画布（8 商城 + 4 首页 + 1 详情），共 52 个画布。审计器按 `object-fit: contain` 的真实渲染内容框反查白底源图像素：

- 背景点：727 点，全部 `rgb(255,255,255)`。
- 产品点：59 点，属于产品本体或缩放抗锯齿过渡，不做白色判定。
- 商城卡片 1px 分隔线：100 点，属于原有卡片信息区边界，不作为图片留白纳入白底判定。
- `/uploads/white/**` 请求 404 数量：0。
- 所有加载图片 `object-fit: contain`、`object-position: 50% 50%`、`filter: none`。

### 加载失败态

拦截 Sony A7M4 白底资源后，详情左侧 `.gallery-panel` 计算背景仍为 `rgb(255,255,255)`，截图四角也全部为 `rgb(255,255,255)`，不出现暖底或碎图图标。截图：

![equipment detail load failure](frontend/visual-audit/phase-6-4-e/screenshots/equipment-detail-load-failure.png)

## 5. 回归保护

| 回归项 | 结果 |
| --- | --- |
| 商城初始数量 | 8 |
| 分类筛选后数量 | 2 |
| 重置筛选 | 8 |
| 价格升序首项 | SD卡 128G，价格 ¥10/天 |
| 分页 | 当前单页，分页控件按原设计隐藏 |
| Sony 详情标题 | Sony A7M4 |
| 预约表单 | 可见，含时间输入、数量控制和“立即预约” |
| Body / Design Tokens | 未修改，页面外围仍为暖纸色 |
| 摄影师页 | `.resource-image--equipment` 命中数 0，未影响人员图片逻辑 |
| Banner / 作品 / 头像 | 未修改对应资源逻辑和文件 |
| Git | 未提交、未暂存、未 reset、未 clean |
| 后端 / 数据库 / JWT / 预约逻辑 | 未修改 |

## 6. 构建与自动化测试

| 项目 | 命令 | 结果 |
| --- | --- | --- |
| 前端单元测试 | `npm run test` | 8/8 通过，0 失败 |
| 生产构建 | `npm run build` | 成功，`vite v8.2.1`，2357 modules transformed |
| 构建警告 | chunk size | 仅保留既有超过 500 kB 警告；本次未升级依赖 |

## 7. 遗留问题与后续规范

1. 当前 48 个白底衍生文件已覆盖 8 个现有商品。后续新增器材若仍使用 `equipment--{id}--{slug}-1600.webp` 命名，应先运行 [normalize-equipment-white-backgrounds.mjs](scripts/normalize-equipment-white-backgrounds.mjs) 生成 `/uploads/white/` 衍生文件再上架。
2. 若管理员上传任意命名且自带暖底的业务图，前端不会猜测或自动改写 URL；必须先在资源层完成白底处理，否则展示画布虽为白色，图片自身背景仍可能非白。
3. `uploads/white/` 位于既有 uploads ignore 规则内。人工验收和运行依赖本机已生成的 48 个文件；本次未擅自修改 `.gitignore` 或提交文件。
4. DJI Mavic 3 原图中产品底部/腿部有极浅阴影，处理脚本保守保留了部分接近背景的过渡像素。目视无明显暖色残留；若人工验收要求消除全部软阴影，需要单独人工确认阴影归属后再处理。

## 8. 最终验收结论

满足最终唯一验收标准：

- 图片文件自身可确认背景留白为 `#FFFFFF`。
- 前端完整展示画布为 `#FFFFFF`。
- 商城 8 件、首页 4 件、详情左侧完整画布在不同视口下均无暖灰横条、米黄横条或非白留白。
- 图片保持原比例、居中、`contain`，未裁剪、未拉伸。
- 页面外围暖纸色和墨色编辑风保持不变。
