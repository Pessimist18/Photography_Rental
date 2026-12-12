# Phase D7 报告：G7 静态资源受控暂存、审查与提交

## 1. 执行时间与仓库

- 执行时间：2026-12-11（D6.2 验收后）
- 操作仓库：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2`
- 原始仓库：仅只读 SHA-256 比对

## 2. 执行前 Git 状态（实测 = 预期）

main / fef68badd0e3c19ff0385ef3c6cf2a6d8e800a85 / remote 0 / tag 0 / staged 0 /
tracked 修改 0 / 删除 0 / untracked 130（含 D6、D6.2 报告，任务书已注明允许）。

## 3. G7 清单核对（D0 规则 `uploads/white/** + uploads/.gitkeep + frontend/src/assets/images/** + frontend/public/**`）

| 组 | 数量 | 说明 |
|---|---:|---|
| uploads/white/*.webp | 48 | 器材白底发布图 |
| uploads/.gitkeep | 1 | 目录占位 |
| frontend/src/assets/images/** | 72 | 71 WebP（home 33 / misc 6 / login 2 / personnel 30）+ index.js 图片索引模块 |
| frontend/public/*.webp | 2 | og 分享图 + 品牌分享图 |
| **合计（工作区现存）** | **123** | 与原始仓库逐一比对 123/123 SHA-256 一致，0 缺失 0 额外 |

任务书预期 122 与实际的 1 文件差异：`frontend/src/assets/images/index.js`（图片索引模块，
应用运行必需代码，位于 assets 目录内）——D0 报告的 71 只统计了 WebP 未计入该 .js 文件；
D0 报告 G7 总数 124 = 当前 123 + favicon.svg（已在历史 HEAD 中，无操作）。差异已完整解释。

## 4. SHA-256 与完整性

- 123/123 与原始仓库 SHA-256 完全一致
- 零字节文件：0；本次未修改、未压缩、未重命名、未转换任何图片

## 5. 图片格式 / 尺寸 / 解码审计（WebP 二进制头解析，121 张图）

- 全部 121 张为合法 RIFF/WEBP 容器，格式异常 0
- 可解析尺寸全部符合清单比例系：480/960/1600（1:1 器材默认）、480x600/960x1200/1600x2000（4:5）、
  480x640/960x1280/1600x2133（3:4，登录/理念图）、1200 系（misc）
- 48 张 white/ 为 VP8X 扩展格式；其余为 VP8/VP8L 简单格式
- 解码损坏 / 无法解析：0

## 6. EXIF 与元数据审计

- 48 张 white/ 图含 EXIF 元数据块（VP8X 标志位实测）
- EXIF 内容 **0 处 GPS 坐标**
- 内容为器材白底产品摄影（无人物肖像），IMAGE_MANIFEST 记录为项目自有素材
- 未做任何删除/改写（任务要求只读保留）

## 7. SVG 安全检查

favicon.svg（已在历史 HEAD 中，非本提交新增）：无 script 标签、无事件属性、无外部引用，9.5 KB。

## 8. 资源授权审计

- `docs/IMAGE_LICENSES.md` 已在 G6 提交：CC BY-SA 4.0（Wikimedia/Dmitry Makeev）署名、
  CC0/Unsplash/自有素材分类与实际槽位一致
- MIT LICENSE 明确注明仅覆盖源代码、不覆盖图片素材
- IMAGE_MANIFEST 与 LICENSES 交叉一致；无授权来源不明的资源进入本提交

## 9. 顶层 uploads 78 张排除验证

顶层 `uploads/*.webp`（78 张，本地运行时资源）保持 gitignore 忽略状态：
暂存区 0 个顶层 uploads 文件；提交内容 0 个顶层 uploads 文件（实测）。

## 10. 暂存与提交

- 123 个显式路径逐个 `git add --`，无 . / -A
- `--check`：exit 0；越界 0；删除/重命名 0
- 提交：`ec728f3` "chore(release): add G7 static assets"
  父提交 fef68ba；123 files changed, 187 insertions(+)（187 行 = .gitkeep 1 + index.js 186）

## 11. 提交后 Git 状态

- HEAD：ec728f3（父 = fef68ba，线性追加）
- 工作区剩余：M=0、D=0、??=7（G8 scripts 5 + D6 报告 + D6.2 报告）
- Staged 0；remote 0；tag 0
- 历史：d2b9844 -> G1 -> G2 -> G3 -> G4 -> G5 -> G6 -> security -> G7(ec728f3)

## 12. 累计进度

G1-G7 已提交（7+52+47+6+25+39+123 = 299 个文件变更入库）；
仅剩 G8 工具链（scripts/ 5 个文件）与报告归属确认。

## 13. 边界遵守情况

- 原始仓库、cleaned-repo-fresh、mirror、快照、归档：未触碰
- 数据库 / SQL / Flyway / 服务 / 测试：未执行
- 图片内容：未修改 / 未压缩 / 未重命名 / 未转换
- push / remote / tag / 历史改写 / reset / clean / amend：未执行
- G8 scripts 文件：未暂存、未提交

## 14. 最终结论：PASS
