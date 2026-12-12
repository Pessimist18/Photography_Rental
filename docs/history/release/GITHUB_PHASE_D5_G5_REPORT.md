# Phase D5 报告：G5 测试文件受控暂存、审查与提交

## 1. 执行时间与仓库

- 执行时间：2026-12-11（G4 验收后）
- 操作仓库：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2`
- 原始仓库：仅只读 SHA-256 比对

## 2. 执行前 Git 状态（实测 = 预期）

main / f756119795c0f28a9904504598f61ecd38e95edb / remote 0 / tag 0 / staged 0 /
M=1（README.md，G6） / D=0 / ??=189（含 D4 报告，与任务书口径一致）。

## 3. G5 原始分组清单来源与构成

来源：Phase D0 分组规则（`backend/src/test/**` + `frontend/e2e/**` + `*.test.js`），D0 记录 G5 = 27。

| 构成 | 数量 |
|---|---:|
| tracked 未修改（暂存无操作） | 2（ImageUploadValidatorTest、PageResultTest） |
| untracked 新增 | 25 |
| 修改 / 删除 | 0 / 0 |
| **合计** | **27** |

## 4. SHA-256 完整性

25/25 untracked 文件与原始完全一致；2 个 tracked 文件仅 EOL 表示差异（归一化一致，
与 G1/G2 的 checkout CRLF 现象同类）；0 实质差异、0 缺失。

## 5. 测试类别统计（27 个文件）

| 类别 | 数量 | 说明 |
|---|---:|---|
| 后端单元测试（common/dto/service） | 10 | JUnit 5 + AssertJ |
| 后端 Spring 配置/安全/MockMvc 测试 | 8 | config 5 + controller 3 |
| 后端数据库集成测试（环境变量门控） | 5 | @EnabledIfEnvironmentVariable(PHASE*_DB_TEST=true) |
| 前端单元测试（node --test） | 2 | requestError、orderRules |
| Playwright E2E（Mock API） | 2 | equipment、phase5 |

## 6. 测试代码专项审计

- 断言完整，未发现空测试或无效断言
- 无 Thread.sleep / waitForTimeout / 固定等待
- 无本地绝对路径、无机器特定配置依赖
- 无被禁用测试；DB 集成测试以环境变量门控跳过属设计行为（CI 有真实 MySQL 覆盖）
- **Mock 与真实边界如实区分**：Playwright 2 个 spec 通过 page.route 拦截 /api 请求，
  属 Mock API 浏览器测试，不是真实后端 E2E（与 README/审计报告表述一致）

## 7. 数据库与外部服务边界审计

- DB 集成测试：默认跳过；启用时要求 PHASE*_TEST_DB_URL（MySQL JDBC 格式校验），
  指向隔离测试库；无生产地址、无危险清理 SQL
- 校验器测试使用 `db.example` 占位域名（RFC 保留示例域）
- E2E：仅 Mock（route.fulfill），不依赖真实后端
- 无外部服务依赖、无共享数据破坏行为

## 8. 测试数据与凭据审计

- `test-password` / `e2e-token-*` / `test-user` / `test-admin`：明显虚构 Mock 数据
- `13800138000` / `user@example.com` / `example.test`：保留示例值（非真实个人信息）
- ConfigurationProfileTest 断言配置模板文本（`${DB_PASSWORD:123456}` 等），
  为验证生产校验器行为的既定设计，已在 A-C 验收
- 真实凭据 / 真实用户数据：**0**

## 9. 敏感信息扫描（工作区 + 暂存内容）

私钥 / AKIA / ghp_ / github_pat_ / xox / AIzaSy / 旧 JWT 密钥串 / 本地绝对路径：
**全部 0 命中**。

## 10. 显式暂存与差异审查

- 27 个显式路径逐个 `git add --`（2 个未修改 tracked 为无操作）
- 暂存差异：**25 A，4335 insertions**；越界 0；二进制 0；`--check` 干净（exit 0）
- staged diff 全量审查：仅测试资产，无报告/缓存/构建产物/生产数据混入

## 11. 提交信息

```text
commit fe795fcea30903999e0c3d24dfe21bfb152d2f5b
parent  f756119795c0f28a9904504598f61ecd38e95edb
message chore(release): add G5 test files
内容    25 files changed, 4335 insertions(+)
```

## 12. 提交后 Git 状态

- HEAD：fe795fc（父 = f756119，线性追加）
- 工作区剩余：M=1（README.md，G6）、D=0、??=164（189-25，实测一致）
- Staged 0；remote 0；tag 0
- 历史：d2b9844 -> 28c8da0(G1) -> 2a9ff99(G2) -> db5a335(G3) -> f756119(G4) -> fe795fc(G5)

## 13. 累计进度

G1(7) + G2(52) + G3(47) + G4(6) + G5(25) = 137 个文件变更已入库；
待处理：G6 文档（README + docs + 6 份阶段报告 + D0.1 报告同步）、G7 静态资产、G8 工具链。

## 14. 边界遵守情况

- 数据库 / SQL / Flyway / 服务启停 / 测试运行：未执行（仅源码级只读审查）
- 原始仓库、cleaned-repo-fresh、mirror、快照、归档：未触碰
- push / remote / tag / 历史改写 / reset / clean：未执行
- G1-G4 提交与 G6-G8 文件：未修改

## 15. 最终结论：PASS
