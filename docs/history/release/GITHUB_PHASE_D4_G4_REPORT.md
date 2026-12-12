# Phase D4 报告：G4 数据库相关文件受控暂存、审查与提交

## 1. 执行时间与仓库

- 执行时间：2026-12-11（G3 验收后）
- 操作仓库：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/cleaned-repo-fresh2`
- 原始仓库：仅只读 SHA-256 比对

## 2. 执行前 Git 状态（实测 = 预期）

main / db5a335795ce398faa970f5a2ff598d4d2ccae78 / remote 0 / tag 0 / staged 0 /
M=1（README.md，G6） / D=0 / ??=194。全部与任务书预期一致。

## 3. G4 原始分组清单来源与构成

来源：Phase D0 分组规则 `^backend/src/main/resources/db/`，D0 记录 G4 = 6。

| 相对路径 | 类型 | 性质 | Git 状态 |
|---|---|---|---|
| db/checks/existing_v2_preflight.sql | SQL | 只读运维诊断（非迁移） | untracked 新增 |
| db/demo/V100__personnel_demo_seed.sql | SQL | 可选演示种子（Flyway 默认路径之外） | untracked 新增 |
| db/schema/V1__initial_schema.sql | SQL | 正式初始结构（9 表） | untracked 新增 |
| db/schema/V2__resource_booking.sql | SQL | 正式结构升级（多态资源+人员表） | untracked 新增 |
| db/schema/V3__personnel_soft_delete.sql | SQL | 正式结构升级（人员软删除） | untracked 新增 |
| db/seed/20261208_personnel_seed.sql | SQL | 历史种子（标注 DO NOT EXECUTE） | untracked 新增 |

tracked 未修改 0、tracked 修改 0、删除 0——G4 全部为新增文件。

## 4. SHA-256 完整性

6/6 与原始仓库完全一致（0 EOL 差异、0 实质差异、0 缺失）。

## 5. 数据库连接与凭据审计

jdbc 连接串 / password= / username= / host= / 3306 / localhost / 内外网 IP / 云服务：
**0 命中**。全部 SQL 文件不含任何连接信息或凭据（连接配置仅存在于 G1 的 yml 环境变量注入）。

## 6. SQL 专项审计

- 结构语句：V1 9 张表（user/category/equipment/equipment_image/order/order_item/
  schedule/maintenance_record/sys_config），V2 增加多态资源列+photographer/makeup_artist 表+2 索引，
  V3 增加软删除列+2 索引；与实体类（含 BookablePersonnel 体系、MyBatis-Plus 逻辑删除配置）一致
- 数据语句：INSERT 仅存在于 demo/seed（8 条人员演示数据：姓名/简介/价格，avatar 为 NULL，
  无手机号/邮箱/证件/密码哈希——PII 扫描 0 命中）
- 破坏性语句：无 DROP TABLE/DATABASE、无 TRUNCATE、无 DELETE FROM；
  V2 的 2 条 UPDATE 为迁移数据回填（resource_type/resource_id），属正常迁移逻辑
- 真实用户数据/生产数据/管理员口令：无
- demo 与正式 schema 分离：demo 刻意置于 Flyway 默认路径之外，生产/测试库不会自动接收

## 7. Flyway 迁移版本检查

- schema 目录：V1 -> V2 -> V3，顺序递增、无重复、无缺失
- 插件位置仅指向 db/schema（cleanDisabled=true、validateMigrationNaming=true）
- db/migration 目录已在 Phase B 移除（重复副本归档至 docs/history），无版本冲突源
- V100 与 seed 不会进入默认迁移路径；preflight 为只读诊断

## 8. 敏感信息扫描（暂存内容双重验证）

私钥 / AKIA / ghp_ / 旧 JWT 密钥串 / jdbc:mysql / 硬编码密码赋值：**全部 0 命中**。

## 9. 显式暂存与差异审查

- 6 个显式路径逐个 `git add --`，无 . / -A
- 暂存差异：**6 A，488 insertions**；越界 0；二进制 0；`--check` 干净（exit 0）
- staged diff 全量审查通过（含 preflight 全文复核）

## 10. 提交信息

```text
commit f756119795c0f28a9904504598f61ecd38e95edb
parent  db5a335795ce398faa970f5a2ff598d4d2ccae78
message chore(release): add G4 release files
内容    6 files changed, 488 insertions(+)（6 A，0 M，0 D）
```

## 11. 提交后 Git 状态

- HEAD：f756119（父 = db5a335，线性追加）
- 工作区剩余：M=1（README.md，G6）、D=0、??=188（194-6，实际核验一致）
- Staged 0；remote 0；tag 0
- 历史：d2b9844 -> 28c8da0(G1) -> 2a9ff99(G2) -> db5a335(G3) -> f756119(G4)

## 12. 累计进度

G1(7) + G2(52) + G3(47) + G4(6) = 112 个文件变更已入库；
待处理：G5 测试、G6 文档（含 4 份阶段报告 + D0.1 审计报告同步）、G7 静态资产、G8 工具链。

## 13. 边界遵守情况

- 数据库 / SQL 执行 / Flyway 执行 / 服务启停：未触碰（仅源码级只读审查）
- 原始仓库、cleaned-repo-fresh、mirror、快照、归档：未触碰
- push / remote / tag / 历史改写 / reset / clean：未执行
- G1-G3 提交与 G5-G8 文件：未修改

## 14. 最终结论：PASS
