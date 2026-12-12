# Phase D6 报告：G6 文档组受控暂存、审查与提交

## 1. 执行时间与仓库

- 执行时间：2026-12-11（G5 验收后）
- 操作仓库：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2`
- 原始仓库：仅只读存在性检查

## 2. 执行前 Git 状态（实测）

main / fe795fcea30903999e0c3d24dfe21bfb152d2f5b / remote 0 / tag 0 / staged 0 /
M=1（README.md）/ D=0 / ??=165（含 D5 报告 +1，D5 报告已注明）。

## 3. G6 清单来源

Phase D0 分组规则（README、docs/**、frontend/README.md、frontend/IMAGE_MANIFEST.md、
GITHUB_RELEASE_AUDIT_REPORT.md、GITHUB_RELEASE_FINAL_REPORT.md，D0 记录 33）
+ 本任务明确授权纳入的阶段报告（D0 迁移报告、D0.1 审计、D1-D5 执行报告）。

## 4. 处理文件清单（40 路径）

- README.md：tracked 修改（Phase B 增补），本次提交
- docs/** 27 个：untracked 新增（含 docs/history 20 个历史归档、IMAGE_LICENSES.md）
- frontend/IMAGE_MANIFEST.md：untracked 新增
- 10 份报告：RELEASE_AUDIT、RELEASE_FINAL、PHASE_C、D0_MIGRATION、D0_1（本次从原始仓库同步）、D1-D5
- frontend/README.md：tracked 未修改，无操作（已在 HEAD 中，不进入本提交）
- 重复提交检查：0（G1-G5 文件无一混入）

## 5. 同步文件 SHA-256

`GITHUB_PHASE_D0_1_AUDIT.md`：98AC90E8（原始）-> 98AC90E8（清洗版），逐字节一致。

## 6. README/docs 一致性检查与修正

发现并修正 3 处（README.md，F16CCB82 -> 3B8ABB50）：

1. 项目结构注释残留 `Redis`（该模块已在 G2 移除）-> 删除
2. Playwright 计数"11 条"与实际 21 条不符（equipment 10 + phase5 11，实测）-> 更正为 21 并标注 Mock API 属性
3. 新增"当前测试基线"条目：后端 116 用例 / 0 失败 / 29 跳过（Phase B 记录，非本阶段重跑）、
   前端 8/8、Playwright 21/21；真实数据库集成、完整真实后端 E2E、视觉回归尚未执行

## 7. 历史报告笔误修正（均经授权，前后 SHA 已记录）

| 文件 | 修正 | 依据 |
|---|---|---|
| GITHUB_PHASE_D0_MIGRATION_REPORT.md §2 | "79 个 + 本地杂项" -> "78 个"并补更正说明（8B2DB980 -> 44310C98） | D0.1 审计实测 409=331+78；本地杂项实为被排除的 .idea/.gitignore |
| GITHUB_PHASE_D1_G1_REPORT.md §7 注 | "?? 计数 243 含本报告" -> "提交时 243 不含本报告，创建后 244"（FCB3E0D7 -> E0F2410B） | D1.1 只读复核确认统计时点 |
| GITHUB_PHASE_D3_G3_REPORT.md §9 | "?? 217 -> 217（无变化）" -> "217 -> 193（24 个转入暂存）"（BDA79B27 -> E4A5AA2F） | 24 个 untracked 暂存后必然移出 ??，D3-B 实测 194 佐证 |

D2/D4/D5 报告经复核无客观笔误，保留原始执行事实。

## 8. 敏感信息扫描（40 文件）

- 私钥 / AKIA / ghp_ 实值 / xox / AIzaSy：0
- `github_pat_` 4 处命中：均为审计报告中扫描规则名称文本（"0 命中"表述），非凭据
- 旧 JWT 密钥基础串 3 行命中：RELEASE_AUDIT（证据引用）与 D2 报告（扫描规则名）——
  属已公开、已决定轮换作废的旧值的审计证据记录；推送前历史清洗与密钥轮换计划不变
- 本地绝对路径：历史报告与阶段报告中 24 行（备份/归档路径记录，Phase A 已评估为低风险）

## 9. 暂存与提交

- 暂存：39 个显式路径（1 M + 38 A），无 . / -A；frontend/README.md 未修改未暂存
- `--check`：报告若干 trailing whitespace 与 1 处 EOF 空行——**全部为历史报告与
  IMAGE_MANIFEST 的原生内容**（与原始仓库字节一致，SHA 已验证）；
  任务明确禁止为通过检查而重写历史报告，故作为已解释的已知提示接受（依据任务 §10 判断来源规则）
- 提交：`e63fe20` "docs(release): add G6 release documentation"
  父提交 fe795fc；39 files changed, 8799 insertions(+), 44 deletions(-)（1 M + 38 A）；越界 0

## 10. 提交后 Git 状态

- 工作区：M=0、D=0、??=128（G7 资产 122 + G8 工具链 5 + 本报告 1 = 128，实际核验一致）
- Staged 0；remote 0；tag 0
- 历史：d2b9844 -> G1(28c8da0) -> G2(2a9ff99) -> G3(db5a335) -> G4(f756119) -> G5(fe795fc) -> G6(e63fe20)

## 11. 累计进度

G1-G6 已提交（7+52+47+6+25+39 = 176 个文件变更入库）；
待处理：G7 静态资产（uploads/white 48 + .gitkeep + assets/images 71 + public 2 = 122）、
G8 工具链（scripts 5）、以及本报告自身的后续归属确认。

## 12. 边界遵守情况

- 数据库 / SQL / Flyway / 服务 / 测试运行：未执行
- 原始仓库：仅只读（D0.1 同步源）
- cleaned-repo-fresh / mirror / 快照 / 归档：未触碰
- push / remote / tag / 历史改写 / reset / clean / amend：未执行
- G1-G5 已提交内容与 G7-G8 文件：未修改、未暂存

## 13. 最终结论：PASS
