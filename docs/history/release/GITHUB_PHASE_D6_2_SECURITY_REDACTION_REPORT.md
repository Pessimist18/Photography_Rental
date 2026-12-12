# Phase D6.2 报告：G6 文档 JWT 敏感派生材料清理与安全修正提交

## 1. 执行时间与仓库

- 执行时间：2026-12-11（D6.1 复核后，经人工授权）
- 操作仓库：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2`
- 原始仓库未触碰；备份/mirror/快照/归档未触碰

## 2. 执行前 Git 基线（实测）

main / e63fe20e845d3dc00f0edc190eb3a01507f00d13 / staged 0 / remote 0 / tag 0 /
tracked 修改 0（工作区与 HEAD 一致）。

## 3. D6.1 发现的问题（摘要）

- G6 提交（e63fe20）39 个文件中：完整旧 JWT Secret **0 命中**；
- 2 个文件含旧 Secret 基础字符串（规则名称/证据引用形式）；
- 5 个文件含可重建旧 Secret 的派生说明（构成方式描述）。

## 4. 精确重定位结果（与 D6.1 的差异）

逐行重定位后，实际命中为 **6 个文件、8 行**：

- 候选清单中 `GITHUB_PHASE_D0_1_AUDIT.md` 经精确核查 **0 命中**（其内容仅以
  类别名称指代扫描维度，不含基础字符串或构成方式），故**未修改**该文件。
- 其余 6 个文件命中行与 D6.1 结论一致，全部处理。

## 5. 逐文件修正表

| 文件 | 修改前 SHA-256(前8) | 修改后 SHA-256(前8) | 修改行数 | 修改类别 | 原审计结论保留 |
|---|---|---|---:|---|---|
| GITHUB_PHASE_C_FINAL_AUDIT.md | D3A2C54E | BAA6121B | 2 | 派生说明脱敏（表格维度名 + 规则覆盖描述） | 是 |
| GITHUB_PHASE_D0_MIGRATION_REPORT.md | 44310C98 | EE45F30C | 1 | 派生说明脱敏（扫描维度描述） | 是 |
| GITHUB_PHASE_D1_G1_REPORT.md | E0F2410B | 3ECCE4FD | 1 | 派生说明脱敏（表格维度名） | 是 |
| GITHUB_PHASE_D2_G2_REPORT.md | 8308A8E0 | 9D37BD13 | 1 | 基础字符串替换为 [REDACTED: legacy JWT secret fragment] | 是 |
| GITHUB_RELEASE_AUDIT_REPORT.md | 7650D135 | A9890B5F | 2 | 基础字符串替换（证据引用 + 命令示例） | 是 |
| GITHUB_RELEASE_FINAL_REPORT.md | 8B00CBEB | C35A1F77 | 2 | 派生说明与规则描述脱敏（清洗规则 + 覆盖范围括注） | 是 |

合计：6 个文件、8 行修正。替换后统一使用
`[REDACTED: legacy JWT secret fragment]` 或"构成方式已脱敏"表述；
所有历史审计事实（时间线、提交哈希、扫描结果、轮换要求）完整保留。

## 6. 敏感信息复扫结果（修正后，G6 全部 39 文件）

| 模式 | 命中 |
|---|---:|
| 完整旧 JWT Secret（含其全部已知变体） | **0** |
| 旧 Secret 基础字符串 | **0** |
| 派生说明（构成方式描述） | **0** |
| 私钥 / PEM | **0** |
| AWS AKIA | **0** |
| GitHub PAT | **0**（4 处为规则名称文本） |
| Slack / Google / OpenAI | **0** |
| jdbc 凭据内嵌 | **0** |
| 硬编码 PASSWORD（占位符以外） | **0**（15 处均为 replace-with-* / <占位符> / 本地示例） |

## 7. 暂存与 staged diff 审查

- 暂存：仅 6 个修正文件，显式路径逐个 `git add --`
- `--check`：exit 0
- 新增行（+）中敏感材料命中：**0**
- 删除行（-）中旧材料命中：**8**（即被本次提交移除的内容）
- 无业务代码 / 配置 / 测试 / G7 图片 / G8 脚本 / 其他报告混入

## 8. 提交信息

```text
commit <见下方提交后验证>
parent  e63fe20e845d3dc00f0edc190eb3a01507f00d13
message security(release): redact legacy JWT material from docs
内容    6 files changed, 8 insertions(+), 8 deletions(-)
```

## 9. 提交后 Git 状态

- HEAD：fef68ba（security 修正提交），父 = e63fe20，线性追加
- 工作区：M=0、D=0、??=129（含本报告与此前各项 untracked）
- Staged 0；remote 0；tag 0

## 10. 未完成的安全工作

- 全新随机 JWT_SECRET 轮换：**必须在 force push 前确认完成**（根本性措施）
- GitHub 远程旧历史清洗（force push）：等待单独授权
- 本报告与各阶段报告的最终归属（随 G6 已提交部分 vs 后续文档组）由人工确认

## 11. 边界遵守情况

- 原始仓库、备份/mirror/快照/归档：未触碰
- 数据库 / SQL / Flyway / 服务 / 测试：未执行
- push / remote / tag / amend / rebase / reset / clean：未执行
- G1-G6 原有提交：未修改（本提交为线性追加的安全修正）
- G7/G8 文件：未触碰

## 12. 最终结论：PASS
