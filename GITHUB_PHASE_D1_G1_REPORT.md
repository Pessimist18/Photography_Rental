# Phase D1 报告：G1 首组受控暂存、审查与提交

## 1. 执行仓库路径

`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2`
（唯一操作仓库；原始仓库未做任何写操作）

## 2. 执行前 Git 状态（八项前置检查）

| 检查 | 期望 | 实际 | 结果 |
|---|---|---|---|
| 工作目录 | cleaned-repo-fresh2 | 是 | 通过 |
| 分支 | main | main | 通过 |
| HEAD | d2b9844 | d2b9844 | 通过 |
| remote | 无 | 0 | 通过 |
| 已暂存 | 无 | 0 | 通过 |
| G1 清单一致性 | 与 D0 分组规则一致 | 8 文件，规则复验一致 | 通过 |
| G1 文件存在/内容 | 无意外变化 | 全部存在；与原始工作区哈希一致（见下方 EOL 说明） | 通过 |
| G1 敏感扫描 | 无真实凭据 | 仅预期项（见第 5 节） | 通过 |

**唯一核查差异（已解释）**：`backend/.gitignore` 两仓库字节不同——清洗版 38 个 CRLF、
原始 0 个，归一化换行后内容完全一致；两仓库 git 均判定该文件未修改
（core.autocrlf=true 归一化比对）。属工作区换行表示差异，非内容差异。

## 3. G1 文件清单（8 个）

1. `.gitignore`（修改）
2. `.github/workflows/ci.yml`（修改）
3. `backend/pom.xml`（修改）
4. `backend/.gitignore`（未修改，无操作）
5. `backend/src/main/resources/application.yml`（修改）
6. `backend/src/main/resources/application-dev.yml`（新增）
7. `backend/src/main/resources/application-prod.yml`（新增）
8. `LICENSE`（新增）

## 4. 暂存结果

- 暂存方式：8 个显式路径逐个 `git add -- <path>`，未使用 `.` 或 `-A`
- 暂存差异文件数：**7**（`backend/.gitignore` 与索引一致，无差异，符合未修改事实）
- 构成：4 M（ci.yml 156+/5-、.gitignore 24+、pom.xml 38 行内改动、application.yml 27-）+ 3 A（LICENSE 28+、dev yml 23+、prod yml 21+）；合计 288+/34-
- `git diff --cached` 逐文件人工审查：全部与 Phase B 授权意图一致
  （.gitignore 白名单与本地产物规则、MIT LICENSE、Redis 移除 + Flyway 插件、
  配置迁移到 dev/prod profile、CI 完整流水线）

## 5. 敏感信息扫描结果（暂存内容）

| 模式 | 命中 |
|---|---:|
| 私钥 / AWS AKIA / GitHub ghp_ / github_pat_ / Slack xox / OpenAI sk- / Google AIzaSy | **0** |
| 旧 JWT 密钥串（双写与基础形式） | **0** |

出现且属预期（非泄露）的凭据相关内容：

- ci.yml：MySQL CI 服务容器 `root` 凭据（GitHub 托管运行器上每次运行即创建即销毁的临时容器凭据）
- application-dev.yml：`${DB_PASSWORD:123456}` 与 `${JWT_SECRET:local-dev-only-...}`
  本地开发默认值（明确注释仅本地便利，`ProductionConfigurationValidator` 生产环境拒绝启动）
- application-prod.yml：纯 `${ENV}` 占位符，无默认值
- pom.xml：`jsonwebtoken` groupId 触发 token 子串误报（依赖坐标，非凭据）

个人隐私 / 本地路径扫描：0 命中。

## 6. 提交信息

```text
commit 28c8da0ad07e9550506be06c78f6005233b03d2a
parent  d2b9844f154f7396cd530e745704867ed01802cd
message chore(release): add G1 release files
内容    7 files changed, 288 insertions(+), 34 deletions(-)
```

## 7. 提交后 Git 状态

| 检查 | 结果 |
|---|---|
| HEAD 更新 | d2b9844 -> 28c8da0（父提交验证为 d2b9844，历史线性追加，未重写） |
| 新提交只含 G1 | 是（7 个文件全部属于 G1 清单） |
| 提交文件数量 | 7（8 个 G1 文件中 backend/.gitignore 无差异不进入提交） |
| 工作区剩余未提交 | 47 M + 1 D + 243 ??（与 51-4 / 1 / 245-3+1 完全吻合） |
| 已暂存 | 0 |
| remote / tag / 其他引用 | 0 / 0 / 仅 refs/heads/main |

注：本报告文件自身（GITHUB_PHASE_D1_G1_REPORT.md）为 G6 组成员，
按计划随 G6 提交。提交完成时未跟踪计数为 243（当时本报告尚未创建，不含本报告）；本报告创建后为 244（经 D1.1 只读复核确认）。

## 8. 边界遵守声明

- 原始仓库：只读取（哈希比对），未修改
- cleaned-repo-fresh / repo-mirror / 快照 / 归档：未触碰
- 数据库 / SQL / Flyway：未执行
- git push / push --force / 添加 remote / 历史改写 / reset --hard / git clean：未执行
- G2-G8 文件：未暂存、未提交

## 9. 最终结论：PASS

G1 分组受控暂存、审查与提交全部按规则完成，所有数量核对一致，
无敏感信息泄露，无边界违规。等待人工验收后另行授权 G2。

## 10. 补充记录（执行后核对）

1. 本报告初版被误创建于原始仓库（工具工作目录所致），已立即整体移动至清洗版仓库，
   原始仓库恢复 D1 前状态（HEAD 5a82eee、51 M + 1 D、0 暂存）。误建存活期间未提交、未暂存。
2. 终态计数：原始仓库 51 M + 1 D + 247 ??（247 = 246 + Phase D0.1 审计报告，该报告在 D0.1 阶段创建于原始仓库）；
   清洗版 47 M + 1 D + 244 ??（含本报告）。
3. 遗留同步项：GITHUB_PHASE_D0_1_AUDIT.md（G6 组文档）创建于 D0 迁移之后，目前仅在原始仓库，
   尚未同步至清洗版。应在 G6 暂存前随文档同步一并处理。
