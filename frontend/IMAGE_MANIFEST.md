# IMAGE_MANIFEST

除首屏 Hero 按指定素材保留冬季海岸彩色的轻滤镜外，全站影像统一为「quiet luxury / editorial minimal」：暖灰黑白、左上柔光、低对比、保留暗部、细颗粒。所有最终图均为 WebP；首屏上限 400KB，其余基础图均不超过 300KB。响应式文件按 `480 / 960 / 1600` 生成，名称规则为 `<base>-<width>.webp`。

## 槽位清单

| 槽位 | 基础文件 | 比例 / 尺寸 | alt | 用途 | 兜底 | 来源 |
|---|---|---|---:|---|---|---|
| Home Hero | `src/assets/images/home/home--hero--01.webp` | 16:9 / 2400x1350 | 黄昏雪季海岸线与灯火小镇的宽幅风景 | 首屏背景 | 否 | 本地素材 `mono-makeup-bts/hero_bg_winter_01.jpg` |
| Home 作品 01 | `src/assets/images/home/home--work--01.webp` | 4:5 / 1200x1500 | 白色背景中的定焦镜头特写 | 精选作品 | 否 | Openverse / freestocks.org / CC0 |
| Home 作品 02 | `src/assets/images/home/home--work--02.webp` | 4:5 / 1200x1500 | 影棚灯具反光罩与灯泡的细节特写 | 精选作品 | 否 | Wikimedia Commons / Dmitry Makeev / CC BY-SA 4.0 |
| Home 作品 03 | `src/assets/images/home/home--work--03.webp` | 4:5 / 1200x1500 | 黄昏光线中的人像摄影作品 | 精选作品 | 否 | Unsplash License |
| Home 作品 04 | `src/assets/images/home/home--work--04.webp` | 4:5 / 1200x1500，响应式含 1600x2000 | 化妆师为模特上妆的黑白工作照 | 精选作品 | 否 | 本地素材 `mono-makeup-series/mono_makeup_01.jpg` |
| Home 作品 05 | `src/assets/images/home/home--work--05.webp` | 4:5 / 1200x1500 | 深灰影调中的时尚人像作品 | 精选作品 | 否 | Unsplash License |
| Home 品牌理念 | `src/assets/images/home/home--philosophy--01.webp` | 3:4 / 1200x1600 | 黑白人像，安静克制的摄影风格 | 拱形理念人像 | 否 | Unsplash License |
| Home 服务：器材 | `src/assets/images/home/home--service--equipment.webp` | 4:5 / 1200x1500 | 影棚白色背景中的镜头特写 | 服务入口 | 否 | Openverse / freestocks.org / CC0 |
| Home 服务：摄影师 | `src/assets/images/home/home--service--photographer.webp` | 4:5 / 1200x1500 | 影调安静的人像摄影作品 | 服务入口 | 否 | Unsplash License |
| Home 服务：化妆师 | `src/assets/images/home/home--service--makeup.webp` | 4:5 / 1200x1500，响应式含 1600x2000 | 化妆师为模特上妆的黑白工作照 | 服务入口 | 否 | 本地素材 `mono-makeup-series/mono_makeup_01.jpg` |
| 器材默认：相机 | `src/assets/images/defaults/equipment--default--camera.webp` | 1:1 / 1000x1000 | 无上传图片时的相机类器材默认图 | API images 为空或加载失败 | 是 | Openverse / freestocks.org / CC0 |
| 器材默认：镜头 | `src/assets/images/defaults/equipment--default--lens.webp` | 1:1 / 1000x1000 | 无上传图片时的镜头类器材默认图 | API images 为空或加载失败 | 是 | Openverse / freestocks.org / CC0 |
| 器材默认：灯光 | `src/assets/images/defaults/equipment--default--lighting.webp` | 1:1 / 1000x1000 | 无上传图片时的灯光类器材默认图 | API images 为空或加载失败 | 是 | Wikimedia Commons / Dmitry Makeev / CC BY-SA 4.0 |
| 器材默认：影棚 | `src/assets/images/defaults/equipment--default--studio.webp` | 4:5 / 1200x1500 | 无上传图片时的影棚与置景默认图 | API images 为空或加载失败 | 是 | Wikimedia Commons / Dmitry Makeev / CC BY-SA 4.0 |
| 摄影师默认主图 | `src/assets/images/personnel/personnel--default--photographer.webp` | 3:4 / 1200x1600 | 无上传头像时的摄影师默认像 | avatar 为空或失败 | 是 | Unsplash License |
| 摄影师默认现场 | `src/assets/images/personnel/personnel--default--photographer-work.webp` | 4:5 / 1200x1500 | 摄影师现场静物 | works 为空 | 是 | Openverse / freestocks.org / CC0 |
| 摄影师默认头像 1:1 | `src/assets/images/personnel/personnel--default--photographer-avatar.webp` | 1:1 / 960x960 | 无上传头像时的摄影师方形默认像 | 后台或 1:1 场景 | 是 | Unsplash License |
| 化妆师默认主图 | `src/assets/images/personnel/personnel--default--makeup.webp` | 3:4 / 1200x1600，响应式含 1600x2133 | 化妆师为模特上妆的黑白工作照 | avatar 为空或失败 | 是 | 本地素材 `mono-makeup-series/mono_makeup_01.jpg` |
| 化妆师默认现场 | `src/assets/images/personnel/personnel--default--makeup-work.webp` | 4:5 / 1200x1500，响应式含 1600x2000 | 化妆师为模特上妆的黑白工作照 | works 为空 | 是 | 本地素材 `mono-makeup-series/mono_makeup_01.jpg` |
| 化妆师默认头像 1:1 | `src/assets/images/personnel/personnel--default--makeup-avatar.webp` | 1:1 / 960x960，响应式含 1600x1600 | 化妆师为模特上妆的黑白工作照 | 后台或 1:1 场景 | 是 | 本地素材 `mono-makeup-series/mono_makeup_01.jpg` |
| 订单空态 | `src/assets/images/misc/misc--orders-empty--01.webp` | 4:3 / 1200x900 | 暂无订单时的镜头静物 | 订单列表空态 | 是 | Openverse / freestocks.org / CC0 |
| 登录侧图 | `src/assets/images/misc/misc--login-side--01.webp` | 3:4 / 1200x1600 | 安静影调中的黑白人像 | 桌面登录侧景 | 否 | Unsplash License |
| OG 分享 | `public/og--home--01.webp` | 1200x630 | 黄昏雪季海岸线与灯火小镇的宽幅风景 | 外部分享卡片 | 否 | 本地素材 `mono-makeup-bts/hero_bg_winter_01.jpg` |
| 品牌分享 | `public/brand--share--01.webp` | 1:1 / 1200x1200 | 安静影调中的黑白人像 | Apple touch / 品牌分享 | 否 | Unsplash License |

## 兜底规则

- `ResourceImage` 只显示用户或接口返回的图片；返回空、解析失败或请求失败时显示分类默认图。
- 器材按 `categoryName / name` 关键词匹配 `相机、镜头、灯光、影棚`；无法识别时使用相机默认图。
- 摄影师与化妆师分别使用身份默认图；详情 `works` 仍优先使用后端返回数据，空数据才显示“服务现场”兜底。
- 不修改上传接口，不把默认图写回数据库；用户上传后立即可覆盖默认图。

## 后续新增规范

1. 命名必须全小写中划线：`<page>--<slot>--<index>.webp`。
2. 目录按 `home / equipment / personnel / misc / defaults` 放置；只有 OG 和品牌图放 `public`。
3. 新图先跑样张，再按 [process-editorial-images.py](scripts/process-editorial-images.py) 统一处理：低饱和暖灰、82 质量、固定焦点、响应式导出。
4. 图片必须有中文 alt；纯装饰图用 `alt=""`。所有静态图写 `width` / `height`，非首屏使用 `loading="lazy"`。
5. 首屏 Hero 使用 `fetchpriority="high"` 和 `decoding="async"`；其余图禁止抢占首屏带宽。
6. 新增 CC BY-SA 素材时必须在本文档保留作者与授权；商用项目优先 CC0、PDM 或 Unsplash License。

