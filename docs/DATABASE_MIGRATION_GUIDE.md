# 数据库迁移指南

日期：2026-12-08（Asia/Shanghai）

本指南适用于 Spring Photography Rental 的 MySQL 8.0+ 数据库初始化、版本迁移、现有库接入、备份恢复和独立数据库测试。

## 1. 安全原则

1. 不删除、清空或重建现有业务库。
2. 不运行 `DROP DATABASE`、`TRUNCATE`、`flyway clean`。
3. 迁移前必须备份，并在独立环境预跑。
4. 现有库接入 Flyway 前必须只读核对结构，并由负责人确认 baseline 版本。
5. 业务数据回填只允许补齐迁移字段，不允许静默覆盖已有非空值。
6. 新数据库测试必须使用独立 schema，禁止把 `photography_rental` 当测试库。
7. 无法确认 DDL 安全时停止执行，保留现场并报告差异。

## 2. 版本与执行顺序

| 版本 | 文件 | 作用 | 默认执行 |
| --- | --- | --- | --- |
| `V1` | `backend/src/main/resources/db/schema/V1__initial_schema.sql` | 建立基础业务表：用户、分类、器材、图片、订单、订单明细、档期、维保、系统配置 | 是 |
| `V2` | `backend/src/main/resources/db/schema/V2__resource_booking.sql` | 增加 `resource_type + resource_id + resource_name/quantity`，创建摄影师和化妆师表 | 是 |
| `V3` | `backend/src/main/resources/db/schema/V3__personnel_soft_delete.sql` | 为摄影师、化妆师增加 `deleted` 逻辑删除字段和查询索引 | 是 |
| `V100` | `backend/src/main/resources/db/demo/V100__personnel_demo_seed.sql` | 可选人员演示数据，同名人员存在时跳过 | 否 |

Flyway 版本记录表为 `flyway_schema_history`。默认迁移只读取 `db/schema`，因此 `V100` 不会在普通开发、测试或生产环境自动插入演示人员。新空库的默认版本链是 `V1 -> V2 -> V3`。

`db/migration` 和 `db/seed` 目录不是 Flyway 目录，只保留 2026-12-08 之前的手动迁移和演示种子历史文件，不得执行；正式版本与演示数据分别见 `db/schema` 和 `db/demo`。

Flyway 配置：

- 插件：`org.flywaydb:flyway-maven-plugin:13.13.0`
- MySQL 模块：`org.flywaydb:flyway-mysql:13.13.0`
- 驱动：`com.mysql:mysql-connector-j:8.3.0`
- `baselineOnMigrate=false`
- `cleanDisabled=true`
- `outOfOrder=false`
- `mixed=false`

数据库迁移不随 Spring Boot 应用启动自动执行。应用只负责业务读写，迁移由 Maven 插件显式执行。

## 3. 新环境初始化

先创建目标数据库，例如：

```sql
CREATE DATABASE photography_rental
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
```

设置 Flyway 连接：

```powershell
cd backend
$env:FLYWAY_URL = "jdbc:mysql://localhost:3306/photography_rental?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:FLYWAY_USER = "root"
$env:FLYWAY_PASSWORD = "replace-with-real-password"
```

执行迁移：

```powershell
mvn -B flyway:migrate
```

核对状态：

```powershell
mvn -B flyway:info
```

首次迁移后，业务后端连接仍使用：

```powershell
$env:DB_URL = $env:FLYWAY_URL
$env:DB_USERNAME = $env:FLYWAY_USER
$env:DB_PASSWORD = $env:FLYWAY_PASSWORD
$env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes"
mvn spring-boot:run
```

## 4. 已有数据库接入

禁止直接对已有库运行 `mvn flyway:migrate`，也禁止开启 `baselineOnMigrate`。必须先备份、检查结构，再决定 baseline 版本。

### 4.1 先备份

示例命令在交互提示中输入密码，不要把生产密码写入脚本历史：

```powershell
mysqldump --single-transaction --routines --triggers --no-tablespaces `
  -h 127.0.0.1 -P 3306 -u root `
  photography_rental > photography_rental_before_phase2.sql
```

验证备份文件可读、大小合理，并在独立恢复库中做至少一次恢复演练。

### 4.2 只读预检

当前资源预约结构可执行：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root photography_rental `
  < backend/src/main/resources/db/checks/existing_v2_preflight.sql
```

必须核对：

- 11 张业务表全部存在。
- `order_item.resource_type/resource_id/resource_name` 存在。
- `schedule.resource_type/resource_id/quantity` 存在。
- `idx_order_item_resource`、`idx_schedule_resource_period`、`idx_equipment_time` 存在。
- `order_item` 与 `schedule` 中不存在 `resource_type` 为空但 `equipment_id` 非空的待回填记录。
- `equipment.available_stock` 是否符合当前“时段容量上限”业务语义。

### 4.3 baseline 版本判断

| 现有结构 | baseline 版本 | 后续动作 |
| --- | --- | --- |
| 基础表存在，但没有多态资源字段和人员表 | `1` | 人工确认后 baseline 到 1，再执行 `migrate` 应用 `V2` |
| 已存在多态资源字段、人员表和索引，但没有人员 `deleted` 字段 | `2` | 人工确认后 baseline 到 2，再执行 `migrate` 应用 `V3` |
| 已存在多态资源字段、人员表和 `deleted` 字段，结构与 `V1 + V2 + V3` 一致 | `3` | 人工确认后 baseline 到 3，不再执行历史 DDL |
| 结构未知或部分字段混杂 | 不 baseline | 停止迁移，记录差异并人工制定修复方案 |

当前本机 `photography_rental` 在 Phase 1-3 审计时已验证与 `V1 + V2` 最终结构除 Flyway 历史表外一致，尚无 `V3` 的人员 `deleted` 字段。Phase 4 代码依赖该字段，因此业务库部署前必须按本节流程受控执行 `V3`，不能直接启动新代码。

### 4.4 人工确认后 baseline

已有资源预约结构、尚无 Phase 4 逻辑删除字段：

```powershell
cd backend
$env:FLYWAY_URL = "jdbc:mysql://localhost:3306/photography_rental?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:FLYWAY_USER = "root"
$env:FLYWAY_PASSWORD = "replace-with-real-password"
mvn -B flyway:baseline `
  -Dflyway.baselineVersion=2 `
  -Dflyway.baselineDescription="existing_resource_booking_v2"
mvn -B flyway:migrate
```

基础旧结构且准备应用 `V2`：

```powershell
mvn -B flyway:baseline `
  -Dflyway.baselineVersion=1 `
  -Dflyway.baselineDescription="existing_initial_schema_v1"
mvn -B flyway:migrate
```

baseline 只应在备份、预检、人工确认和独立预跑之后执行。

### 4.5 旧库存容量字段

原 `20261208_resource_booking.sql` 会执行：

```sql
UPDATE equipment SET available_stock = stock;
```

Phase 2 的 `V2` 已移除该业务数据写入。原因是旧库中的 `available_stock` 可能已承载运营数据或旧逻辑扣减值，不能由迁移静默覆盖。

迁移前需要负责人确认：

1. `available_stock` 是否应等于 `stock`。
2. 是否存在进行中订单或旧库存扣减数据。
3. 是否需要专门的、经审批的数据修复脚本。

未确认时不得执行任何库存字段数据修复。

## 5. 可选人员演示数据

仅在需要演示数据时显式增加 `db/demo` 位置：

```powershell
cd backend
mvn -B flyway:migrate `
  "-Dflyway.locations=filesystem:${PWD}/src/main/resources/db/schema,filesystem:${PWD}/src/main/resources/db/demo"
```

该版本为 `V100`，重复执行不会重复插入同名演示人员。生产环境默认不启用。

## 6. 独立数据库测试

优先方案是 Testcontainers MySQL 8.0。当前执行环境没有 Docker 命令，因此本阶段改用本机 MySQL 上的独立 schema 验证，未连接 `photography_rental`。

测试库命名必须以以下前缀之一开头：

- `photography_rental_phase2_test_`
- `photography_rental_phase2_ci_`
- `photography_rental_phase3_test_`
- `photography_rental_phase3_ci_`
- `photography_rental_phase4_test_`
- `photography_rental_phase4_ci_`
- `photography_rental_phase5_test_`
- `photography_rental_phase5_ci_`

`DatabaseMigrationIntegrationTest`、`OrderDetailDatabaseIntegrationTest`、`Phase4BusinessIntegrationTest` 和 `Phase4OrderRollbackIntegrationTest` 会拒绝各自前缀之外的库名，以防误连业务库。

Phase 5 器材库存容量、分类引用保护和历史快照回归使用新的独立 schema：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p `
  -e "CREATE DATABASE photography_rental_phase5_test_local CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
$env:FLYWAY_URL = "jdbc:mysql://127.0.0.1:3306/photography_rental_phase5_test_local?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:FLYWAY_USER = "root"
$env:FLYWAY_PASSWORD = "replace-with-test-password"
mvn -B flyway:migrate
mvn -B flyway:migrate

$env:PHASE5_DB_TEST = "true"
$env:PHASE5_TEST_DB_URL = $env:FLYWAY_URL
$env:PHASE5_TEST_DB_USERNAME = $env:FLYWAY_USER
$env:PHASE5_TEST_DB_PASSWORD = $env:FLYWAY_PASSWORD
mvn -B -Dtest=Phase5BusinessIntegrationTest test
```

已有的 `photography_rental_phase2_test_20261208_01` 已包含 `V100`，不能再作为只允许 `V1`、`V2` 的后续集成测试库。Phase 3 数据库测试必须创建新的独立 schema。

本机示例：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p `
  -e "CREATE DATABASE photography_rental_phase2_test_local CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
$env:FLYWAY_URL = "jdbc:mysql://127.0.0.1:3306/photography_rental_phase2_test_local?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:FLYWAY_USER = "root"
$env:FLYWAY_PASSWORD = "replace-with-test-password"
mvn -B flyway:migrate
mvn -B flyway:migrate

$env:PHASE2_DB_TEST = "true"
$env:PHASE2_TEST_DB_URL = $env:FLYWAY_URL
$env:PHASE2_TEST_DB_USERNAME = $env:FLYWAY_USER
$env:PHASE2_TEST_DB_PASSWORD = $env:FLYWAY_PASSWORD
mvn -B -Dtest=DatabaseMigrationIntegrationTest test
```

Phase 3 订单详情数据库测试使用独立 schema：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p `
  -e "CREATE DATABASE photography_rental_phase3_test_local CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
$env:FLYWAY_URL = "jdbc:mysql://127.0.0.1:3306/photography_rental_phase3_test_local?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:FLYWAY_USER = "root"
$env:FLYWAY_PASSWORD = "replace-with-test-password"
mvn -B flyway:migrate

$env:PHASE3_DB_TEST = "true"
$env:PHASE3_TEST_DB_URL = $env:FLYWAY_URL
$env:PHASE3_TEST_DB_USERNAME = $env:FLYWAY_USER
$env:PHASE3_TEST_DB_PASSWORD = $env:FLYWAY_PASSWORD
mvn -B -Dtest=OrderDetailDatabaseIntegrationTest test
```

Phase 4 并发、回滚和核心业务数据库测试使用新的独立 schema，并必须应用 `V1 -> V2 -> V3`：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p `
  -e "CREATE DATABASE photography_rental_phase4_test_local CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

cd backend
$env:FLYWAY_URL = "jdbc:mysql://127.0.0.1:3306/photography_rental_phase4_test_local?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:FLYWAY_USER = "root"
$env:FLYWAY_PASSWORD = "replace-with-test-password"
mvn -B flyway:migrate

$env:PHASE4_DB_TEST = "true"
$env:PHASE4_TEST_DB_URL = $env:FLYWAY_URL
$env:PHASE4_TEST_DB_USERNAME = $env:FLYWAY_USER
$env:PHASE4_TEST_DB_PASSWORD = $env:FLYWAY_PASSWORD
mvn -B "-Dtest=Phase4BusinessIntegrationTest,Phase4OrderRollbackIntegrationTest" test
```

Phase 4 测试不能复用 Phase 2 的 `V100` schema，也不能以串行单元测试替代真实并发线程。测试会清空自身独立 schema 中的业务表，因此前缀校验是强制安全边界。

验证内容：

- 空库按 `V1 -> V2 -> V3` 顺序迁移。
- 11 张业务表和 `flyway_schema_history` 存在。
- 关键字段、默认值、索引和外键与目标结构一致。
- 第二次 `flyway:migrate` 不重复执行已完成版本。
- 真实 Mapper 查询可执行。
- Phase 3 订单详情集成测试还会验证迁移历史仅包含 `V1`、`V2`，订单明细历史快照不被当前资源主数据覆盖。
- Phase 4 数据库测试验证迁移历史包含 `V1`、`V2`、`V3`，并真实覆盖最后一件库存并发、同一人员重叠预约、反序多资源锁、事务失败回滚、并发状态更新、人员逻辑删除和收入排除押金。

普通 `mvn -B clean test` 不运行数据库集成测试；数据库测试必须单独执行并单独报告。

Phase 4 本次实际专项结果：MySQL `9.6.0`，独立 schema `photography_rental_phase4_test_20261208_01`，`Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`。这只证明本机 MySQL 9.6 环境结果；项目 CI 和文档目标仍为 MySQL 8.0，尚未实际运行。

## 7. 备份与恢复

迁移前备份：

```powershell
mysqldump --single-transaction --routines --triggers --no-tablespaces `
  -h 127.0.0.1 -P 3306 -u root `
  photography_rental > photography_rental_before_migration.sql
```

恢复演练必须使用独立数据库名，不得直接覆盖业务库：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root `
  -e "CREATE DATABASE photography_rental_restore_check CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -h 127.0.0.1 -P 3306 -u root photography_rental_restore_check `
  < photography_rental_before_migration.sql
```

恢复后核对行数、关键表、外键和迁移历史。真正回滚生产环境必须由负责人审批，并采用受控恢复流程。

## 8. 开发、测试、生产执行方式

| 环境 | 执行方式 | 要求 |
| --- | --- | --- |
| 开发 | 本地空库运行 `mvn -B flyway:migrate` | 先确认 `FLYWAY_URL` 指向开发库 |
| 测试/CI | 独立 schema 或 MySQL service 容器运行迁移和 `DatabaseMigrationIntegrationTest` | 不允许连接开发或生产库 |
| 生产 | 备份、预检、人工确认后执行 `flyway:migrate` | 不自动随应用启动；变更窗口内执行并记录 `flyway:info` |

GitHub Actions 的 `database-integration` job 已配置 MySQL 8.0 service 和四个互不共用的 schema，分别重复迁移并运行 Phase 2/3/4/5 专项集成测试。该 workflow 当前尚未推送远端，也没有实际运行记录；本地结果不能自动等同于 GitHub Actions MySQL 8.0 结果。
