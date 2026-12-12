# Phase D2 报告：G2 分组受控暂存、审查与提交

## 1. 执行仓库路径

`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2`
（唯一操作仓库；原始仓库仅做只读哈希比对）

## 2. 执行前 Git 状态

| 检查 | 期望 | 实际 | 结果 |
|---|---|---|---|
| 工作目录 | cleaned-repo-fresh2 | 是 | 通过 |
| 分支 | main | main | 通过 |
| HEAD | 28c8da0ad07e9550506be06c78f6005233b03d2a | 一致 | 通过 |
| remote | 无 | 0 | 通过 |
| 已暂存 | 无 | 0 | 通过 |
| 基线数量 | 47 M + 1 D + 244 ?? | 一致 | 通过 |

## 3. G2 原始分组清单及数量

范围：`backend/src/main/java/**`（D0 分组规则 `^backend/src/main/java/`）。

| 构成 | 数量 |
|---|---:|
| tracked 且未修改（暂存无操作） | 26 |
| tracked 且修改 | 23 |
| untracked 新增 | 28 |
| 已删除（RedisConfig.java） | 1 |
| **合计（范围条目）** | **78** |

**与 D0 记录 77 的差异说明**：D0 的 77 按工作区现存文件计数（不含已删除的 RedisConfig.java）；
本轮含删除条目为 78。78 = 77 + 1（删除项），差异已完整解释。

## 4. 文件存在性与 SHA-256 比对

- 77 个现存文件全部存在，与原始工作区逐一 SHA-256 比对：**71 个一致**。
- 7 个文件字节不同但**归一化换行后内容完全一致**（原始为 LF、清洗版 checkout 为 CRLF，
  两仓库 git 均判定未修改，core.autocrlf=true）：PhotographyRentalApplication、
  ImageUploadValidator、PageResult、MaintenanceRecordController、BookablePersonnel、
  FileUploadService、MaintenanceRecordService。该 7 个文件暂存为无操作，未进入提交。
- 删除项核实：仅 RedisConfig.java。

## 5. 暂存结果

- 暂存方式：78 个显式路径逐个 `git add --`（含 1 个删除路径），未使用 `.` 或 `-A`
- 暂存差异：**52 个文件 = 23 M + 28 A + 1 D**；2581 insertions / 300 deletions
- 越界检查：0（全部位于 backend/src/main/java/）
- 二进制文件：0
- 最大单文件变化：OrderService.java 464 行（无异常大文件）

## 6. 敏感信息扫描结果（工作区与暂存内容双重扫描）

| 模式 | 命中 |
|---|---:|
| 私钥 / AWS AKIA / GitHub ghp_ / github_pat_ / Slack xox / Google AIzaSy | **0** |
| 旧 JWT 密钥串（[REDACTED: legacy JWT secret fragment]） | **0** |
| 个人隐私 / 本地路径 | **0** |

password/secret/token 上下文均为预期业务代码：

- JWT 签名密钥派生（`Keys.hmacShaKeyFor(secret.getBytes(...))`，运行时注入，无硬编码值）
- ProductionConfigurationValidator 中的 `DEV_DB_PASSWORD = "123456"` 与
  `DEV_JWT_SECRET = "local-dev-only-..."` 为**开发默认值检测常量**，
  其存在目的是在生产 profile 启动时拒绝这些值（`Production startup refused`），
  已在 Phase A-C 审计中作为防呆设计验收
- UserService/SecurityConfig 的 BCrypt 编码与 JWT 生成（正常业务逻辑）

## 7. 暂存差异审查结果

- `git diff --cached --stat` / `--name-status` / 完整内容：与 G2 范围完全一致
- RedisConfig.java 为纯删除（deleted file mode，无残留内容）
- 关键变更抽查：OrderService 幂等+资源锁+状态机推进、FileStorageService
  安全上传（魔数校验+路径防护）、ProductionConfigurationValidator 防呆逻辑——均符合预期

## 8. 提交信息

```text
commit 2a9ff996a0ba2b0b3eb60edf1f0b9e87ef1abfae
parent  28c8da0ad07e9550506be06c78f6005233b03d2a
message chore(release): add G2 release files
内容    52 files changed, 2581 insertions(+), 300 deletions(-)
构成    23 M + 28 A + 1 D（仅 backend/src/main/java/，越界 0）
```

## 9. 提交后 Git 状态

| 检查 | 结果 |
|---|---|
| HEAD 更新 | 28c8da0 -> 2a9ff99（父提交 = 28c8da0，线性追加） |
| 只含 G2 | 是（52 个文件全部属于 G2 范围） |
| 数量 | 52（23 M + 28 A + 1 D） |
| 工作区剩余 | 24 M + 0 D + 216 ??（与 47-23 / 1-1 / 244-28 完全吻合） |
| Staged | 0 |
| remote / tag | 0 / 0 |

注：本报告自身为 D2 交付文档，未在 G2 提交内，将在 G6 文档组一并提交。

## 10. 边界遵守情况

- 原始仓库：只读取（哈希比对），未修改
- cleaned-repo-fresh / repo-mirror / 快照 / 归档：未触碰
- 数据库 / SQL / Flyway：未执行
- push / 添加 remote / 历史改写 / reset --hard / git clean：未执行
- G1 已提交内容、G3-G8 文件：未修改、未重新暂存
- G6 文档同步（D0.1 报告）：按本轮禁止事项未提前执行

## 11. 最终结论：PASS

G2 分组受控暂存、审查与提交全部按规则完成：数量精确吻合（52 = 23+28+1），
0 越界、0 敏感信息、0 二进制，两处计数差异（78 vs 77、7 个 EOL 文件）均已解释。
等待人工验收后另行授权 G3。
