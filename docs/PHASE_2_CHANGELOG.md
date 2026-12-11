# Phase 2 数据库初始化与迁移治理变更记录

日期：2026-12-08（Asia/Shanghai）

范围：解决 `P0-01` 与 `P2-02`，建立完整基础 schema、版本化 Flyway 迁移、独立数据库验证、现有库安全接入方案和文档。

本阶段未删除、清空或重建现有业务数据库，未修改订单、档期、用户、器材等业务数据，未自动提交或推送 Git。

## 1. 交付结果

- 新增 Flyway `V1__initial_schema.sql`，从空库创建基础业务表。
- 新增 Flyway `V2__resource_booking.sql`，建立 `resource_type + resource_id` 多态资源模型和人员表。
- 原资源预约迁移整理为 `V2`，但移除对 `equipment.available_stock` 的自动业务数据重置。
- 原人员演示数据整理为可选 `V100__personnel_demo_seed.sql`，默认迁移不执行。
- `backend/pom.xml` 接入 Flyway `13.13.0` Maven 插件、`flyway-mysql` 和 MySQL JDBC 驱动。
- Flyway 禁止 clean，关闭自动 baseline，关闭乱序迁移和 mixed 迁移。
- 新增现有库只读预检 SQL。
- 新增独立 MySQL schema 的 Schema/Mapper 集成测试。
- CI 工作流中已配置 MySQL 8.0 `database-migration` job，但该改动尚未推送至远端，因此没有实际 CI 运行记录，不能视为 CI 验证已通过。
- 更新 README 与开发基线，新增迁移指南。

## 2. 数据库版本

| 顺序 | 版本 | 名称 | 作用 |
| --- | --- | --- | --- |
| 1 | `V1` | `initial schema` | 基础表与初始外键、索引 |
| 2 | `V2` | `resource booking` | 多态资源字段、资源索引、摄影师/化妆师表 |
| 可选 | `V100` | `personnel demo seed` | 2 名摄影师和 2 名化妆师演示数据 |

默认 Flyway location 只包含 `backend/src/main/resources/db/schema`。

## 3. 最终结构

`V1 + V2` 最终覆盖 11 张业务表：

1. `user`
2. `category`
3. `equipment`
4. `equipment_image`
5. `order`
6. `order_item`
7. `schedule`
8. `photographer`
9. `makeup_artist`
10. `maintenance_record`
11. `sys_config`

关键兼容点：

- 订单状态仍为 `PENDING / PAID / RENTING / COMPLETED / CANCELLED / OVERDUE`。
- 档期状态仍为 `BOOKED / ACTIVE / COMPLETED / CANCELLED`。
- `equipment.available_stock` 保持“时段容量上限”语义，不在迁移中自动改写。
- `order_item` 保留 `equipment_id`、`equipment_name`、价格和押金快照。
- `order_item`、`schedule` 保留 `resource_type + resource_id` 多态资源模型。
- 人员历史订单依赖 `resource_name` 快照，不增加不存在的物理外键。
- `order_item`、`schedule`、`maintenance_record` 的既有外键删除行为保持不变。

## 4. 实际库差异结论

本机实际库为 MySQL `9.6.0`，项目兼容目标为 MySQL 8.0+。

只读读取 `SHOW CREATE TABLE` 并逐项比对后：

- 当前实际库已具备资源预约结构。
- `V1 + V2` 测试库的 11 张业务表列、类型、可空性、默认值、索引和外键与当前实际库一致。
- 除 `flyway_schema_history` 外未发现结构差异。
- 当前实际库人员表使用 `utf8mb4_0900_ai_ci`，其余业务表使用 `utf8mb4_unicode_ci`；迁移保留相同设置。
- `sys_config` 当前没有 Java Entity 或 Mapper，已按要求纳入 schema 但未虚构业务代码。
- Entity/Mapper 使用的字段均存在于最终 schema，没有发现需要擅自修改生产结构的代码/DDL 冲突。

## 5. 验证结果

### 5.1 空库初始化

测试 schema：`photography_rental_phase2_test_20261208_01`。

结果：

- Flyway 验证 2 个默认迁移。
- 成功执行 `V1 - initial schema`。
- 成功执行 `V2 - resource booking`。
- 最终版本为 `2`。
- 11 张业务表和 `flyway_schema_history` 存在。

### 5.2 重复执行

同一测试库第二次执行 `mvn -B flyway:migrate`：

- `Current version: 2`
- `Schema is up to date. No migration necessary.`
- 历史表仍只有 `V1`、`V2` 两条成功记录。

### 5.3 可选人员种子

显式加入 `db/demo` 后：

- 成功执行 `V100 - personnel demo seed`。
- 插入 2 名摄影师、2 名化妆师。
- 再次执行仍显示 up to date，没有重复插入。

### 5.4 Mapper 集成测试

执行：

```powershell
mvn -B -Dtest=DatabaseMigrationIntegrationTest test
```

真实结果：

```text
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

覆盖：

- 业务表和迁移历史存在。
- `V1 -> V2` 顺序正确。
- 关键字段、默认值、索引存在。
- 9 个 BaseMapper 查询可执行。
- 档期数量汇总、人员冲突、收入趋势、订单状态分布、热门器材查询可执行。

### 5.5 回归测试结果

```powershell
cd backend
mvn -B clean test
```

真实结果：`Tests run: 38, Failures: 0, Errors: 0, Skipped: 4`，`BUILD SUCCESS`。其中 4 个 Skip 是未设置独立数据库测试环境时按设计禁用的 `DatabaseMigrationIntegrationTest`；数据库专项测试已单独执行并通过。

```powershell
cd frontend
npm test
npm run build
```

真实结果：前端 `5/5` 测试通过；Vite 生产构建成功，仍存在既有的大 chunk 告警。

```powershell
git diff --check
```

真实结果：命令退出码 0，无空白错误。

### 5.6 测试环境限制

Docker 命令在本机不可用，因此本阶段没有使用 Testcontainers。数据库验证使用本机 MySQL 上唯一命名的独立测试 schema，未连接或修改 `photography_rental`。CI 工作流已配置 MySQL 8.0 service 作为隔离验证方案，但该提交尚未推送至远端，当前没有任何 CI 实际运行记录，不能声称 CI 验证已通过。

## 6. 修改文件

| 文件 | 作用 |
| --- | --- |
| `backend/src/main/resources/db/schema/V1__initial_schema.sql` | 完整基础表、索引、外键 |
| `backend/src/main/resources/db/schema/V2__resource_booking.sql` | 资源预约增量迁移和人员表 |
| `backend/src/main/resources/db/demo/V100__personnel_demo_seed.sql` | 可选人员演示数据 |
| `backend/src/main/resources/db/checks/existing_v2_preflight.sql` | 现有库只读预检 |
| `backend/pom.xml` | Flyway Maven 插件、版本、MySQL 模块和驱动 |
| `backend/src/test/java/com/photography/rental/db/DatabaseMigrationIntegrationTest.java` | 独立数据库 Schema/Mapper 集成测试 |
| `.github/workflows/ci.yml` | MySQL 8.0 迁移 CI |
| `README.md` | 初始化、迁移、测试和环境说明 |
| `docs/DEVELOPMENT_BASELINE.md` | 标记 P0-01、P2-02 完成和实际库差异 |
| `docs/DATABASE_MIGRATION_GUIDE.md` | 迁移、baseline、备份、恢复和测试指南 |
| `docs/PHASE_2_CHANGELOG.md` | 本阶段交付记录 |

旧文件 `backend/src/main/resources/db/migration/20261208_resource_booking.sql` 与 `backend/src/main/resources/db/seed/20261208_personnel_seed.sql` 保留为历史参考，不再作为默认迁移入口。

## 7. 未解决事项

1. 本机没有 Docker，Testcontainers 验证未在本机执行；CI MySQL 8.0 `database-migration` job 仅完成配置，尚未推送远端，因此尚无实际运行记录，待推送后才能确认可重复验证结果。
2. 当前实际业务库尚未接入 Flyway；接入需要先备份、预检、人工确认 baseline，本阶段未对现有库写入迁移历史表。
3. 旧库存字段是否需要在特定环境做数据修复，必须由业务负责人确认，不能由通用迁移自动处理。
4. `sys_config` 已建表，但当前代码仍未读取配置项，属于后续业务改造范围。

## 8. Phase 3 判断

数据库空库初始化、版本迁移、重复执行、关键结构和 Mapper 查询已可复现验证。`P0-01` 与 `P2-02` 可以标记完成。

可以进入 Phase 3，但现有生产/开发业务库接入 Flyway 前仍必须完成备份、只读预检和人工 baseline 确认。
