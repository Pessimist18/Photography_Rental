# MAKEUP IMAGE REPLACE MANIFEST

生成时间：2026-12-10 22:00。版本号：`20261210-220000`。

## 源图

| 键 | 源图 | 原始尺寸 | 用途 |
|---|---|---:|---|
| `makeup` | `C:/Users/Q/Desktop/Text/mono-makeup-series/mono_makeup_01.jpg` | 3072x3840 | 黑白化妆工作照，替换全部旧化妆图裁切 |
| `hero` | `C:/Users/Q/Desktop/Text/mono-makeup-bts/hero_bg_winter_01.jpg` | 3840x2160 | 用户补充指定的首页背景与 OG 分享图 |

## 定位结论

旧化妆图实体主要分布在首页与前端默认资源；未发现 `backend/uploads`、`uploads` 或数据库字段中存在旧图 URL。感知哈希在活跃资源扫描中最低距离为 20，旧图的紧凑构图、宽幅裁切、3:4 与 1:1 版本均已被替换。

首页 Hero 原先也是同一旧化妆图的宽幅裁切；OG 分享图与 Hero 同源。按用户补充要求，这两个位置改用冬季海岸图。

## 替换清单

| 旧槽位 | 新文件 | 尺寸 / 比例 | 使用页面 | 状态 |
|---|---|---:|---|---|
| `home--hero--01(.webp / -480 / -960 / -1600)` | 同名新文件，内容来自冬季海岸图 | 2400x1350；480x270；960x540；1600x900 / 16:9 | 首页首屏背景 | 已替换 |
| `og--home--01.webp` | 同名新文件，内容来自冬季海岸图 | 1200x630 / 约 1.91:1 | `frontend/index.html` OG 卡片 | 已替换 |
| `home--work--04(.webp / -480 / -960 / -1600)` | 同名新文件，内容来自黑白化妆图 | 1200x1500；480x600；960x1200；1600x2000 / 4:5 | 首页 Selected Works | 已替换 |
| `home--service--makeup(.webp / -480 / -960 / -1600)` | 同名新文件，内容来自黑白化妆图 | 1200x1500；480x600；960x1200；1600x2000 / 4:5 | 首页化妆师服务入口 | 已替换 |
| `personnel--default--makeup(.webp / -480 / -960 / -1600)` | 同名新文件，内容来自黑白化妆图 | 1200x1600；480x640；960x1280；1600x2133 / 3:4 | 化妆师列表与详情头像兜底 | 已替换 |
| `personnel--default--makeup-work(.webp / -480 / -960 / -1600)` | 同名新文件，内容来自黑白化妆图 | 1200x1500；480x600；960x1200；1600x2000 / 4:5 | 化妆师详情“服务现场”兜底 | 已替换 |
| `personnel--default--makeup-avatar(.webp / -480 / -960 / -1600)` | 同名新文件，内容来自黑白化妆图 | 960x960；480x480；1600x1600 / 1:1 | 后台或 1:1 场景兜底 | 已替换 |

所有相关引用已追加 `?v=20261210-220000`。静态资源沿用现有文件名，旧内容备份后再覆盖，因此构建缓存和 Vite 哈希会自然变化。

## 数据库与 Seed

已检查：

- `photographer.avatar`
- `makeup_artist.avatar`
- `equipment.images`
- `equipment_image.url`
- `sys_config.config_value`

本次未发现旧图 URL，也未修改任何数据库字段、业务逻辑、表结构或上传接口。当前化妆师记录仍使用各自的人像档案图，不是本次旧化妆图。

## 处理规则

- 化妆图：校正方向、sRGB、黑白、轻微提亮与对比统一，仅裁切和压缩，不重绘、不换脸、不重新上色。
- 冬季海岸图：校正方向、sRGB、轻微影调统一，保留原彩色；首页 CSS 从近灰度滤镜改为保留色彩的轻滤镜。
- 化妆图按 4:5、3:4、1:1 分开裁切；两人头部、手部与刷具均保留。
- 首页 Hero 保留 16:9 全景；OG 从源图顶部下移 144px 后裁至 1200x630，保留山体与村庄。
- 导出均为 WebP。非首屏上限 300KB，首屏上限 400KB；实际最大文件为 211,080 bytes。

## 回滚

备份目录：`backend/uploads/_backup/makeup-image-20261210/`。其中包含本次覆盖前的 18 个实体文件、`rollback.json` 与 `rollback.sql`。

回滚文件示例（从项目根目录执行 PowerShell）：

```powershell
$backup = "backend/uploads/_backup/makeup-image-20261210"
Copy-Item "$backup/frontend/src/assets/images/home/*" "frontend/src/assets/images/home/" -Recurse -Force
Copy-Item "$backup/frontend/src/assets/images/personnel/*" "frontend/src/assets/images/personnel/" -Recurse -Force
Copy-Item "$backup/frontend/public/og--home--01.webp" "frontend/public/" -Force
```

本次没有数据库字段变更，`rollback.sql` 为空变更说明。若需回退引用，将 `frontend/src/assets/images/index.js`、`frontend/index.html` 中版本号 `20261210-220000` 恢复为替换前状态，或使用 Git 恢复这些文本文件。

## 可复用脚本

```powershell
# 预览
node scripts/replace-makeup-image.mjs

# 应用
node scripts/replace-makeup-image.mjs --apply

# 自定义源图
node scripts/replace-makeup-image.mjs --apply `
  --source "C:/Users/Q/Desktop/Text/mono-makeup-series/mono_makeup_01.jpg" `
  --hero-source "C:/Users/Q/Desktop/Text/mono-makeup-bts/hero_bg_winter_01.jpg"
```

默认 dry-run；只有加 `--apply` 才写入。脚本会先备份旧文件，再导出并生成回滚 JSON/SQL。

## 验证

- 前端测试：`npm test`，8 passed / 0 failed。
- 前端构建：`npm run build` 成功；仅有既有的 chunk 大小警告。
- 活跃资源 pHash 扫描：180 张图，最低距离 20，未发现旧化妆图或其紧凑裁切。
- Playwright 截图：`frontend/scripts/makeup-image-visual-audit.mjs`，1440/1024/768/390 四档，共 35 张。
- 截图目录：`frontend/visual-audit/makeup-image-replace/`。
- 自动审计：0 破图、0 横向滚动；首页、摄影师列表、化妆师列表、三位化妆师详情、后台化妆师管理、移动端菜单均通过。
