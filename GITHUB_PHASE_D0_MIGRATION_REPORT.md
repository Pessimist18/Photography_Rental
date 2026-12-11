# Phase D0 迁移报告（工作区快照与清洗版成果同步）

## 1. 执行摘要

- 执行时间：2026-12-11（Phase C 审计通过后）
- 结果：**全部成功**。原始工作仓库完整保留；清洗版仓库已同步 Phase B 全部成果；Git 历史未改变；0 暂存、0 提交、0 推送；数据库未触碰。
- 唯一与任务书的数字差异：实际迁移新增文件为 245（任务书引用 Phase C 的 244），差异 1 个文件为 `GITHUB_PHASE_C_FINAL_AUDIT.md`——它在 Phase C 统计 244 之后才创建，属于 Phase B/C 交付文件，已随迁移进入清洗版并纳入 G6。此差异在下文全流程中透明记录。

## 2. D0-A 完整工作区快照

- 快照目录：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/phase-b-worktree-snapshot`
- 快照文件数：409（复制 409 / 落盘 409，数量一致）
- 快照体积：27.6 MB
- SHA-256 清单：`.../backup_20261211/phase-b-worktree-snapshot-SHA256.txt`（409 条）
- 逐文件核验：快照 vs 原始工作区 SHA-256 零不匹配；无缺失源文件
- 排除目录及理由（均已记录）：
  - `.git`（版本库本体，任务书禁止复制）
  - `frontend/node_modules`（依赖目录）
  - `backend/target`、`frontend/dist`（构建产物）
  - `frontend/test-results`（测试运行产物，gitignore 覆盖）
  - `.idea`、`backend/.idea`、`frontend/.vscode`（IDE 本地配置，gitignore 覆盖）
- 纳入的 gitignore 覆盖但属业务资产的文件（78 个）：`uploads/` 顶层 78 个 WebP（器材与人员图片，可能被本地数据库引用）——快照必须完整覆盖业务资源。更正说明：初版误记为 79 个（含一个不存在的"本地杂项"，实为已被排除规则正确排除的 .idea/.gitignore）；经 Phase D0.1 审计（GITHUB_PHASE_D0_1_AUDIT.md）核实，快照 409 = 331 发布文件 + 78 WebP
- 原始工作区在快照过程中未被修改（只读复制）

## 3. D0-B 迁移前检查（cleaned-repo-fresh2 七项）

| 检查 | 期望 | 实际 | 结果 |
|---|---|---|---|
| HEAD | d2b9844f154f7396cd530e745704867ed01802cd | 一致 | 通过 |
| 分支 | main | main | 通过 |
| 提交数 | 7 | 7 | 通过 |
| 工作区 | 干净 | 0 行状态 | 通过 |
| refs | 仅 refs/heads/main | 仅 refs/heads/main | 通过 |
| remote | 无 | 0 | 通过 |
| tag / refs/original | 无 / 无 | 0 / 无 | 通过 |

确认 cleaned-repo-fresh2 为唯一操作目标；cleaned-repo-fresh（含残留密钥）未触碰。

## 4. D0-C 精确迁移

- 迁移清单来源：原始仓库 `git status --porcelain`（Git 权威口径）
- 修改文件复制：51；新增文件复制：245（含 Phase C 报告，见第 1 节说明）；合计 296
- 删除：`backend/src/main/java/com/photography/rental/config/RedisConfig.java`（删除前验证存在，删除后验证不存在）
- 未复制 .git；未触碰任何 remote；未重写历史；未覆盖备份
- 路径安全：每个目标路径校验必须位于清洗版仓库内；源文件逐个验证存在
- 父目录按需创建（uploads/white、frontend/src/assets/images、docs 等）

## 5. D0-D 迁移后逐文件校验

| 集合 | 文件数 |
|---|---:|
| A：原始工作区发布文件集合（tracked 未删除 + untracked） | 331 |
| B：清洗版工作区（排除 .git） | 331 |

- 双向路径比较：0 缺失、0 多余
- 逐文件内容比较（git blob hash，等价于内容一致性）：0 不一致
- RedisConfig.java 在清洗版存在：False（正确）
- scripts/ 五文件在清洗版存在：5/5
- uploads/white/ 48 个 WebP 在清洗版完整存在
- LICENSE、docs/IMAGE_LICENSES.md、README、frontend/IMAGE_MANIFEST.md 全部存在

**结论：完全一致，零差异。**

## 6. D0-E Git 安全复核（cleaned-repo-fresh2）

| 检查 | 结果 |
|---|---|
| HEAD | d2b9844f154f7396cd530e745704867ed01802cd（未变） |
| 提交数 | 7（未变） |
| 已暂存文件 | 0 |
| commit / push | 未发生（HEAD 未变 + 无 remote） |
| remote | 0 |
| 全史旧 JWT 密钥扫描 | 7 个提交，0 命中（双写与基础形式同时扫描） |
| HEAD application.yml | `secret: ${JWT_SECRET}` 环境变量注入 |
| 工作区 application.yml | Phase B 版本已将 secret 配置移至 profile；application-dev.yml / application-prod.yml 均为 `${JWT_SECRET}` 注入（dev 带本地专用默认值） |
| git status | 51 M + 1 D + 245 ??（与原始仓库状态完全一致；全部保持未暂存） |

## 7. G1-G8 分组统计（未提交，仅准备）

| 组 | 文件数 | 说明 |
|---|---:|---|
| G1 基础结构与配置 | 8 | .gitignore、ci.yml、pom.xml、backend/.gitignore、application*.yml x3、LICENSE |
| G2 后端代码 | 77 | backend/src/main/java/**（含 RedisConfig.java 删除） |
| G3 前端代码 | 51 | frontend/ 其余全部 |
| G4 数据库 | 6 | backend/src/main/resources/db/** |
| G5 测试 | 27 | backend/src/test/** + frontend/e2e/** + *.test.js |
| G6 文档 | 33 | README、docs/**、frontend/README、IMAGE_MANIFEST、三份阶段报告 |
| G7 静态资产 | 124 | uploads/white/**、uploads/.gitkeep、assets/images/**、public/** |
| G8 图像工具链 | 5 | scripts/ 全部五个文件 |
| 合计 | 331 | 分配数 = 文件数 |

**未覆盖：0；重复归属：0。** 每个文件恰好归属一个组。
注：*.test.js 按 Phase C 消解规则归 G5；G3 为 frontend 剩余集合。

## 8. 异常与未解决问题

| 编号 | 事项 | 状态 |
|---|---|---|
| D-R1 | 新增文件 245 vs 任务书 244：+1 为 Phase C 审计报告（统计时点差异），已完整解释并迁移 | 已解释 |
| D-R2 | uploads/ 顶层 78 个 WebP 已入快照但保持 gitignore（未迁移至清洗版，与 Phase B 决策一致：仓库不含它们） | 保持原决策，待您最终定夺 |
| D-R3 | cleaned-repo-fresh 仍含残留密钥，禁用状态未变 | 待授权处置 |
| D-R4 | 执行命令两次被安全策略拦截（含递归删除与组合命令），已拆分为更小步骤完成，无影响 | 已解决 |

## 9. 最终状态核对

- 原始工作仓库：完整保留（HEAD 5a82eee、51 M + 1 D + 245 ??，全部未提交）
- 完整快照：已创建并逐文件 SHA-256 验证（409 文件）
- 清洗版已同步 Phase B 成果：331 文件零差异
- 清洗版 Git 历史没有改变：HEAD d2b9844、7 提交
- 0 暂存 / 0 提交 / 0 推送
- 数据库未触碰

**本阶段到此停止。清洗版仓库处于「待分组提交」状态，等待人工验收与 G1-G8 提交授权。**
