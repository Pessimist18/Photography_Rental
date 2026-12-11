# Phase C 最终审计报告（发布前只读审计）

## 1. 审计信息

- 审计时间：2026-12-11（Phase B 完成后、任何 Git 提交操作之前）
- 审计模式：**只读**。本阶段唯一新增文件为本报告；未执行任何 Git 写操作、未连接数据库、未修改任何现有文件。
- 结论：**PASS WITH CONDITIONS**（满足第 10 节条件后允许进入 G1-G7 分组提交）

## 2. 仓库与备份定位（全部实际验证存在）

| 角色 | 绝对路径 | HEAD | 分支 | 提交数 | remote | 工作区 |
|---|---|---|---|---:|---|---|
| 原始工作仓库 | C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental | 5a82eee | main | 10（含 refs/original 遗留链 3） | origin = GitHub | 51 M + 1 D + 244 ?? |
| 清洗版仓库（唯一有效） | C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2 | d2b9844 | main | 7 | 无 | 干净 |
| 中间尝试（不完整清洗，禁用） | .../backup_20261211/cleaned-repo-fresh | 82ace83 | main | 7 | 无 | 干净 |
| 硬链接尝试（filter-repo 拒绝执行） | .../backup_20261211/cleaned-repo | - | - | - | 无 | - |
| Git 镜像备份 | .../backup_20261211/repo-mirror.git | 5a82eee（bare） | main | 10 | 指向原始仓库（备份属性，无害） | bare |
| 文件级备份 | .../backup_20261211/worktree-modified（51 个修改文件的 Phase B 前内容） | - | - | - | - | - |
| 归档目录 | C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_archive_20261211（visual-audit/tmp-imagegen/备份/未引用资产/删除副本） | - | - | - | - | - |

注意：备份区存在三个 cleaned 仓库。**只有 cleaned-repo-fresh2 完成了彻底清洗**；
cleaned-repo-fresh 使用了不完整规则，经扫描仍有 5 个提交含旧密钥基础形式（见第 6 节），必须视为禁用。

## 3. 三种文件树之间的差异（C2 核心结论）

| 树 | 内容 | 规模 |
|---|---|---:|
| 原始仓库 HEAD 树 | 已提交旧状态 | 87 文件 |
| 清洗版 HEAD 树 | 同上（tree hash 均为 a4e482b，blob 级完全一致） | 87 文件 |
| 原始仓库工作区（Phase B 完成态） | HEAD + 全部 Phase B 成果 | 330 文件（git 忽略规则口径） |

**工作区 vs 清洗版 HEAD 逐文件比较结果**（blob hash 全量比对，明细见
backup_20261211/phase_c_tree_diff_accurate.txt）：

| 状态 | 数量 | 说明 |
|---|---:|---|
| IDENTICAL | 35 | 已在 HEAD 中且未改动，无需提交 |
| MODIFIED | 51 | 与 git status M 完全吻合 |
| NEW | 244 | 与 git status ?? 完全吻合 |
| DELETED | 1 | RedisConfig.java（Phase B 已删） |

**核心问题回答：清洗版 HEAD 不包含 Phase B 的任何修改与新增成果。**
它仅是旧 HEAD（87 文件）的历史重写版。Phase B 全部成果（51 改 + 244 增 + 1 删）
目前只存在于原始工作仓库的工作区。这与 Phase B 计划一致：
G1-G7 分组提交的目标仓库必须是 cleaned-repo-fresh2，提交完成后其 HEAD 才会包含全部成果。
本审计已明确区分「清洗前后 HEAD 树一致」（已验证成立）与
「清洗版 HEAD 等于 Phase B 工作区」（当前不成立，提交后成立）。

## 4. G1-G7 文件归属审计表（C3）

对 330 个工作区文件按最终报告第 8 节分组规则做全量归属（多规则按 G5 优先消解）：

| 组 | 文件数 | 内容 | 状态 |
|---|---:|---|---|
| G1 基础结构与配置 | 8 | .gitignore、ci.yml、pom.xml、backend/.gitignore、application*.yml x3、LICENSE | 完整 |
| G2 后端代码 | 77 | backend/src/main/java/**（含 RedisConfig.java 删除差异） | 完整 |
| G3 前端代码 | 51 | frontend/ 其余全部（index.html、package*、vite/playwright 配置、src 非 test 非资产非清单） | 完整 |
| G4 数据库 | 6 | backend/src/main/resources/db/** | 完整 |
| G5 测试 | 27 | backend/src/test/**（23）+ frontend/e2e/**（2）+ frontend/src 内 *.test.js（2） | 完整 |
| G6 文档 | 32 | README、docs/**、frontend/README、IMAGE_MANIFEST、两份审计报告 | 完整 |
| G7 静态资产 | 124 | uploads/white/**（48）+ uploads/.gitkeep + frontend/src/assets/images/**（71）+ frontend/public/** | 完整 |
| 未覆盖 | 5 | scripts/（normalize-equipment-white-backgrounds.mjs、product-photo-mappings.json、replace-makeup-image.mjs、sync-personnel-portraits.mjs、sync-product-photos.mjs） | 缺口 |

- 重复覆盖：0（最终报告 G3/G5 对 *.test.js 的措辞歧义经规则消解：测试文件归 G5；提交时建议在 commit message 注明）。
- 未覆盖：scripts/ 5 个文件（Phase B 报告称"可选提交"，但分组计划未列）。**提交前必须二选一：新增 G8 工具链组，或明确决定不提交并在记录中注明。**
- uploads/white/ 白名单：复核通过（check-ignore 不命中、dry-run 可加入，48 个 WebP 完整）。
- LICENSE / docs/IMAGE_LICENSES.md / README / frontend/IMAGE_MANIFEST.md：全部存在。
- 差异中的 51 MODIFIED + 244 NEW + 1 DELETED 全部落在 G1-G7 覆盖范围内（scripts/ 除外）。

## 5. Git 状态与历史关系汇总

- 原始仓库：本地 main 领先 origin/main 2 个提交（39fe09a、5a82eee 未推送），落后 0；refs/original 遗留链仍存在于本地与镜像（备份完整性的一部分）。
- 清洗版仓库：唯一 ref refs/heads/main = d2b9844；7 提交；无 tag、无 remote、无 refs/original；工作树干净。
- 清洗版 main 与原始 main：同一棵树、不同历史（重写提交哈希）。

## 6. JWT 历史安全复核（C4，清洗版仓库）

| 检查项 | 结果 |
|---|---|
| 可达提交数 | 7 |
| 旧密钥（构成方式已脱敏）命中提交 | 0 |
| 旧密钥基础（截断）形式命中提交 | 0 |
| 常见密钥模式（私钥/AWS/GitHub/OpenAI/Slack/Google） | 0 |
| refs | 仅 refs/heads/main |
| tags / remotes / refs/original | 0 / 0 / 无 |
| HEAD application.yml | secret 为 ${JWT_SECRET} 注入（redis 块与 DB 默认值属旧 HEAD 内容，G1/G2 提交后即被 Phase B 版本替换） |

对照：中间尝试仓库 cleaned-repo-fresh 扫描出 5 个提交仍含旧密钥基础形式
（其清洗规则只覆盖了部分匹配模式）。该目录必须视为禁用；建议后续经授权删除或深度隔离，
本阶段只读未处理。

## 7. GitHub 远程关系（C5）

| 项 | 结果 |
|---|---|
| 远程地址 | https://github.com/Pessimist18/Photography_Rental.git（原始仓库 origin；清洗版无 remote） |
| GitHub 远程 ref | 仅 refs/heads/main = cc79e37（无其他分支、无标签） |
| 原始 main vs 远程 main | ahead 2 / behind 0 |
| 清洗版 main vs 远程 main | 历史不相关（merge-base 不存在，cleaned 仓库中不存在 cc79e37 与 5a82eee 对象），只能 force push |
| 远程公开风险 | GitHub 上的 cc79e37 历史链仍包含旧 JWT 密钥（8 个提交、application.yml 与 README 两类文件），在 force push 完成并轮换密钥前持续暴露 |

## 8. 全新克隆运行条件（C6）

就绪项（工作区实测）：

- README 含 环境变量/本地运行/构建与测试/部署说明/许可证/安全注意事项 全部章节；
- JWT_SECRET 链路完整：application-dev.yml、application-prod.yml 环境变量注入 + ProductionConfigurationValidator 生产拒绝逻辑；
- uploads/white/ 48 个 WebP 在库且白名单生效；
- vite 代理 /api 与 /uploads 到 8080 正确；
- docs/DATABASE_MIGRATION_GUIDE.md、LICENSE、IMAGE_LICENSES、IMAGE_MANIFEST 齐全；
- CI 工作流工作区版（较 HEAD +156/-5 行，含 MySQL 隔离集成与 Playwright）随 G1 入库后生效。

尚未实际验证（依赖提交完成）：

1. 全新克隆端到端运行（当前清洗版 HEAD 缺 Phase B 文件，克隆只能得到旧 87 文件）；
2. Flyway 迁移在全新 MySQL 上的执行（本阶段禁止连库）；
3. 全站视觉走查与真实浏览器回归。

## 9. 未解决问题

| 编号 | 问题 | 等级 |
|---|---|---|
| C-R1 | GitHub 远程仍公开含旧密钥历史，直至 force push + 密钥轮换完成 | 高（时效性风险） |
| C-R2 | Phase B 成果尚未进入任何 Git 历史（仅存在于原始工作区单副本 + 51 文件级备份） | 高（完整性依赖流程） |
| C-R3 | scripts/ 5 文件未分组 | 中（提交前决策） |
| C-R4 | cleaned-repo-fresh 含残留密钥（5 提交），位于备份区 | 中（隔离即可，需授权清理） |
| C-R5 | 原始仓库与镜像中的 refs/original 链含最早历史（含密钥） | 中（备份属性保留；推送目标不含它们） |
| C-R6 | 全新克隆运行、数据库迁移、视觉回归未实测 | 中（条件验证项） |

## 10. 结论：PASS WITH CONDITIONS

允许进入 G1-G7 分组提交，但必须逐条满足以下条件：

1. **提交目标仓库必须是 cleaned-repo-fresh2**（d2b9844）。原始工作仓库本地历史含旧密钥，禁止作为推送源。
2. **提交前解决 scripts/ 5 个文件的归属**：新增 G8 工具链组提交，或明确决定不提交并记录。两者均可，不允许沉默缺失。
3. 提交全部完成后，在 cleaned-repo-fresh2 内复验：git status 干净、工作区与 HEAD 树 blob 级一致、全史密钥扫描 0 命中。
4. force push 前必须完成一次全新克隆实测运行（第 8 节三项未验证项中至少第 1 项），把推定结论转为实证。
5. force push（需单独授权）成功后，立即在所有真实环境部署全新随机 JWT_SECRET，旧密钥永久作废。
6. cleaned-repo-fresh 标记禁用；对其实施删除或隔离前需您的明确授权（本阶段未动）。

## 11. 建议的下一步

1. 您确认 scripts/ 归属（G8 或排除）与提交授权；
2. 在 cleaned-repo-fresh2 按 G1-G7（及可选 G8）逐组提交，每组提交后复跑对应测试；
3. 提交完成 -> 全新克隆实测 -> 密钥终扫 -> 授权 force push -> 轮换 JWT_SECRET；
4. 推送完成后清理与收尾（禁用目录处置、原始仓库退役或对齐、GitHub 仓库补 description/topics）。

**本审计到此停止。未执行任何暂存、提交、推送操作；未修复任何发现的问题。**
