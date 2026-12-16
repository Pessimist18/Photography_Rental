# 摄影装备租赁管理系统

面向摄影器材租赁场景的前后端分离 Web 应用，覆盖器材展示、在线预订、订单审批、租赁状态流转、维保记录、数据统计和图片上传。

[![CI](https://github.com/Pessimist18/Photography_Rental/actions/workflows/ci.yml/badge.svg)](https://github.com/Pessimist18/Photography_Rental/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-17-blue)](https://openjdk.org/projects/jdk/17/)
[![Vue](https://img.shields.io/badge/Vue-3-42b883)](https://vuejs.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow)](LICENSE)

## 界面预览

| 首页 | 器材商城 |
| --- | --- |
| <img src="docs/screenshots/01-home.webp" width="100%" alt="首页：黄昏雪季海岸线与品牌主张"> | <img src="docs/screenshots/02-equipment.webp" width="100%" alt="器材商城：分类、品牌筛选与商品卡片"> |

| 器材详情与预约 | 管理后台看板 |
| --- | --- |
| <img src="docs/screenshots/03-equipment-detail.webp" width="100%" alt="器材详情：白底产品图、库存与预约表单"> | <img src="docs/screenshots/04-admin-dashboard.webp" width="100%" alt="管理后台看板：统计卡片与订单列表"> |

| 器材管理 | 订单管理 |
| --- | --- |
| <img src="docs/screenshots/05-admin-equipment.webp" width="100%" alt="器材管理：库存容量、上下架、图片上传"> | <img src="docs/screenshots/06-admin-orders.webp" width="100%" alt="订单管理：状态筛选、审批与分页"> |

| 数据图表 | 登录 |
| --- | --- |
| <img src="docs/screenshots/07-admin-charts.webp" width="100%" alt="数据图表：收入趋势、订单状态分布与热门器材"> | <img src="docs/screenshots/08-login.webp" width="100%" alt="登录页：冬季海岸线背景"> |

> 截图基于本地演示数据，由 `tools/capture-readme-screenshots.mjs` 自动生成（Chrome 1600×1000，WebP）。

## 技术栈

### 后端

| 组件 | 版本 / 说明 |
| --- | --- |
| Java | 17 |
| Spring Boot | 3.2.5 |
| Spring Security + JWT | 无状态认证与角色鉴权 |
| MyBatis-Plus | 3.5.5，ORM 与分页插件 |
| MySQL | 业务数据存储 |
| Validation | 请求参数校验 |
| JUnit 5 + Mockito | 单元测试 |

### 前端

| 组件 | 版本 / 说明 |
| --- | --- |
| Vue | 3.5 |
| Vite | 8.x |
| Element Plus | UI 组件库（按需引入，只打包用到的组件与样式） |
| Pinia | 登录状态与角色状态 |
| Vue Router | 路由与管理员守卫 |
| Axios | API 请求封装 |
| ECharts | 收入、热门器材、订单状态图表（按需注册图表与交互组件） |

## 核心功能

### 用户端

- 注册、登录、JWT 身份认证
- 器材分类浏览、关键词搜索、详情查看
- 按租赁时间创建订单：器材按时段占用总量校验多库存，摄影师/化妆师按独占档期校验
- 查看个人订单、订单详情、取消待审核订单、归还租赁器材
- 用户订单支持状态筛选和分页

### 管理端

- 数据看板：器材数、订单数、用户数、待审核订单数、订单列表（按资源类型、名称排序）
- 器材管理：新增、基础信息编辑、分类绑定、价格和押金维护、上架 / 下架 / 维修状态切换、图片上传
- 器材库存容量调整：先读取 `BOOKED / ACTIVE` 档期的并发占用峰值；新容量低于峰值时拒绝，并在器材行锁下执行，避免和下单竞态
- 分类管理：新增、编辑、删除；分类仍被器材引用时拒绝删除，不会级联删除器材
- 订单管理：分页筛选、订单详情、审批通过、拒绝并释放档期
- 维保管理：分页筛选、新建记录、状态流转
- 数据图表：近 7 天创建且已完成订单的租金及服务费（扣优惠，不含押金）、热门器材 Top 5、订单状态分布

## 业务规则

### 订单状态

```text
PENDING -> PAID -> RENTING -> COMPLETED
   |                   |
   |                   +-> OVERDUE -> COMPLETED
   +-> CANCELLED
```

- 创建订单时在同一事务内完成资源校验、建单、订单明细和档期创建。
- 器材档期按 `quantity` 汇总占用数量，校验公式为：`已占用总数 + 本次数量 <= availableStock`；允许时段重叠，只要库存未耗尽。
- 摄影师、化妆师是独占资源，同一 `resourceType + resourceId` 在目标时段存在 `BOOKED / ACTIVE` 重叠档期时直接拒绝。
- 重叠判断统一使用：`start_time < 目标结束时间 AND end_time > 目标开始时间`。
- `availableStock` 作为时段容量上限使用，不再在下单时直接递减；取消/归还通过档期状态变化释放时段占用。
- 管理端调整库存容量时，服务端先加器材行锁，再计算目标器材所有 `BOOKED / ACTIVE` 档期在时间轴上的最大并发占用；新容量低于峰值会返回明确业务错误。
- 定时任务将到期的 `PAID` 订单转为 `RENTING` 或 `OVERDUE`，并将档期从 `BOOKED` 转为 `ACTIVE`。
- 管理员仅可审批或拒绝 `PENDING` 订单；用户仅可取消 `PENDING` 订单。
- 当前项目没有独立支付流水和退款流程，`PAID` 由管理员审批触发，因此已审批订单不由用户直接取消。
- 归还仅允许 `RENTING` 或 `OVERDUE -> COMPLETED`，终态订单不能被重复审批、取消或归还。
- 订单、明细和档期写入失败时在同一事务内回滚；多资源加锁顺序固定为器材、摄影师、化妆师，并按类型内 ID 升序。

### 权限

- 公开接口：登录、注册、分类和器材浏览、上传图片访问。
- 登录接口：订单创建、个人订单、订单详情、用户信息。
- 管理员接口：`/api/admin/**`、`/api/upload`。
- 用户订单详情在后端校验订单归属，用户只能查看自己的订单；管理员可以查看任意订单详情。
- JWT 请求会重新查询用户状态和角色，禁用用户的旧 Token 不再生效。

### 图片上传

- 上传扩展名限定为 `jpg / jpeg / png / gif`，同时校验文件大小和文件头，不能通过只改扩展名绕过。
- 保存文件使用随机 UUID 文件名；目录解析和归一化后必须仍在配置的上传根目录内。
- 上传接口先保存本次请求创建的文件，再执行数据库关联事务；数据库关联失败时只补偿删除本次请求返回的 `StoredFile`，不接受或推断用户传入的删除路径。
- 补偿删除失败只记录错误日志，不会把无关文件路径暴露成可删除接口；已有数据库记录关联的文件不会被该机制删除。

## 项目结构

```text
Spring_Photography_Rental/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/photography/rental/
│       │   ├── common/       # 响应、异常、JWT、分页、图片校验
│       │   ├── config/       # Security、Web、MyBatis-Plus
│       │   ├── controller/   # REST 控制器
│       │   ├── dto/          # 请求与响应 DTO
│       │   ├── entity/       # 数据库实体
│       │   ├── mapper/       # MyBatis-Plus Mapper
│       │   └── service/      # 业务服务
│       ├── main/resources/
│       │   ├── application.yml
│       │   └── db/
│       │       ├── schema/   # Flyway V1 基础表、V2 资源预约、V3 人员逻辑删除
│       │       ├── demo/     # 可选 V100 人员演示数据
│       │       └── checks/   # 现有库只读预检 SQL
│       └── test/java/         # 后端单元测试
├── frontend/
│   ├── package.json
│   ├── vite.config.js
│   └── src/
│       ├── api/              # Axios 与接口定义
│       ├── router/           # 路由与角色守卫
│       ├── store/            # Pinia 用户状态
│       └── views/            # 用户端和管理端页面
├── uploads/                  # 上传文件目录
├── .github/workflows/ci.yml  # 后端测试 + MySQL 8.0 集成测试 + 前端测试与 Playwright
├── PROJECT_PLAN.md           # 开发、联调与验收计划
└── README.md
```

## 数据模型

| 表 | 说明 |
| --- | --- |
| `user` | 用户、角色、账号状态 |
| `category` | 器材分类 |
| `equipment` | 器材信息、库存、状态、图片 JSON |
| `equipment_image` | 器材图片明细与排序 |
| `order` | 订单主表 |
| `order_item` | 订单器材快照明细 |
| `schedule` | 器材/人员预约档期、资源类型与占用数量 |
| `photographer` | 摄影师基础信息、日服务费、可预约状态 |
| `makeup_artist` | 化妆师基础信息、日服务费、可预约状态 |
| `maintenance_record` | 维保类型、费用、状态和创建人 |
| `sys_config` | 系统配置键值表 |

摄影师和化妆师使用 `deleted` 逻辑删除字段。存在 `BOOKED/ACTIVE` 档期时服务端拒绝删除；逻辑删除后公开查询和后台列表隐藏该人员，历史订单仍读取 `order_item` 名称快照。

## 后端接口概览

| 模块 | 路径 |
| --- | --- |
| 认证 | `/api/auth/login`、`/api/auth/register` |
| 用户 | `/api/user/info` |
| 分类 | `/api/categories/list` |
| 器材 | `/api/equipment/list`、`/api/equipment/{id}` |
| 摄影师 | `/api/photographers/list`、`/api/photographers/{id}` |
| 化妆师 | `/api/makeup-artists/list`、`/api/makeup-artists/{id}` |
| 订单 | `/api/orders/create`、`/api/orders/my`、`GET /api/orders/{id}`、`/api/orders/cancel/{id}`、`/api/orders/complete/{id}` |
| 后台看板 | `/api/admin/dashboard` |
| 后台器材 | `/api/admin/equipment/list`、`POST /api/admin/equipment`、`PUT /api/admin/equipment/{id}`、`PUT /api/admin/equipment/{id}/stock`、`PUT /api/admin/equipment/status/{id}` |
| 后台分类 | `/api/admin/categories/list`、`POST /api/admin/categories`、`PUT /api/admin/categories/{id}`、`DELETE /api/admin/categories/{id}` |
| 后台摄影师 | `/api/admin/photographers/list`、`POST/PUT/DELETE /api/admin/photographers` |
| 后台化妆师 | `/api/admin/makeup-artists/list`、`POST/PUT/DELETE /api/admin/makeup-artists` |
| 后台订单 | `/api/admin/orders/list`、`GET /api/admin/orders/{id}`、`/api/admin/orders/approve/{id}`、`/api/admin/orders/reject/{id}` |
| 后台用户 | `/api/admin/users/list` |
| 维保 | `/api/admin/maintenance/list`、`/api/admin/maintenance/create`、`/api/admin/maintenance/status/{id}` |
| 图表 | `/api/admin/charts` |
| 上传 | `/api/upload` |

分页接口统一返回：

```json
{
  "records": [],
  "total": 0,
  "page": 1,
  "size": 10
}
```

资源类型统一为：`EQUIPMENT`、`PHOTOGRAPHER`、`MAKEUP_ARTIST`。下单示例：

```json
{
  "startTime": "2026-12-10 09:00:00",
  "endTime": "2026-12-10 18:00:00",
  "remark": "棚拍",
  "items": [
    {
      "resourceType": "EQUIPMENT",
      "resourceId": 1,
      "quantity": 2
    },
    {
      "resourceType": "PHOTOGRAPHER",
      "resourceId": 10,
      "quantity": 1
    }
  ]
}
```

旧版器材请求仍兼容 `equipmentId`；人员请求必须传 `resourceType`、`resourceId`，且 `quantity` 固定为 `1`。

订单详情返回订单金额、状态、租赁时间、租赁天数、备注、明细列表以及每条明细的历史快照。历史快照字段来自 `order_item`，不会因器材或人员主数据后续改名、调价而改变。

## 环境变量

默认 Spring profile 是 `dev`；生产启动必须显式使用 `prod`。

| 变量 | 开发默认 | 生产要求 |
| --- | --- | --- |
| `DB_URL` | 本地 `photography_rental` JDBC 地址 | 必填，明确环境 JDBC 地址 |
| `DB_USERNAME` | `root` | 必填 |
| `DB_PASSWORD` | **无默认值，必须自行设置** | 必填；生产拒绝开发默认值 |
| `JWT_SECRET` | 本地开发专用 32 字节示例值 | 必填；至少 32 字节；生产拒绝开发默认值 |
| `UPLOAD_DIR` | `../uploads/` | 必填；生产必须是绝对目录路径，作为上传文件边界 |
| `FRONTEND_DIST_DIR` | `../frontend/dist/` | 可选；独立 Nginx 托管前端时不配置 |
| `CORS_ALLOWED_ORIGINS` | 本地 `5173 / 5174` 来源 | 可选；留空表示关闭跨域，启用时必须是显式合法来源列表 |
| `JWT_EXPIRATION_MS` | `86400000` | 可选 |
| `FLYWAY_URL` | 无，迁移命令单独设置 | 可选，迁移命令单独设置 |
| `FLYWAY_USER` | 无，迁移命令单独设置 | 可选，迁移命令单独设置 |
| `FLYWAY_PASSWORD` | 无，迁移命令单独设置 | 可选，迁移命令单独设置 |
| `UPLOAD_MAX_FILE_SIZE` | `5MB` | 可选 |
| `UPLOAD_MAX_REQUEST_SIZE` | `6MB` | 可选 |
| `ORDER_STATUS_REFRESH_INTERVAL` | `60000` | 可选 |
| `APP_TIME_ZONE` | `Asia/Shanghai` | 可选 |

生产缺失数据库 URL、用户名、密码、JWT Secret 或上传目录时会因配置解析失败启动；数据库密码、JWT Secret、上传目录、显式前端目录和显式 CORS 来源还由 `ProductionConfigurationValidator` 校验，空值、纯空白、不安全路径、空白来源或明显非法来源会直接阻止启动。生产 MyBatis SQL 日志使用 `NoLoggingImpl`，开发环境保留 SQL stdout 便于排查。

## 本地运行

### 1. 初始化数据库

数据库迁移不会随应用启动自动执行。空库必须先通过 Flyway 建表：

```powershell
cd backend
$env:FLYWAY_URL = "jdbc:mysql://localhost:3306/photography_rental?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:FLYWAY_USER = "root"
$env:FLYWAY_PASSWORD = "<your-local-password>"
mvn -B flyway:migrate
```

已有数据库不得直接执行上述命令。先按 [数据库迁移指南](docs/DATABASE_MIGRATION_GUIDE.md) 备份、检查并人工确认 baseline。

### 2. 配置环境变量

仓库不包含任何可用凭据，数据库口令必须自行提供。复制模板后按需修改：

```powershell
Copy-Item .env.example .env
# 编辑 .env：至少设置 DB_PASSWORD
```

Spring Boot 不直接读取 `.env`，请在 shell / IDE 运行配置中导出对应变量。PowerShell 示例：

```powershell
$env:DB_PASSWORD = "your-local-password"
$env:DB_URL = "jdbc:mysql://localhost:3306/photography_rental?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
```

`JWT_SECRET` 缺省使用开发占位值（仅供本地开箱运行，生产启动会拒绝该值）；需要固定登录态时可自行设置至少 32 字节的密钥。

### 3. 启动后端

```powershell
cd backend
mvn spring-boot:run
```

后端默认地址：`http://localhost:8080`。默认 profile 为 `dev`，SQL 日志输出到 stdout；生产必须显式使用 `prod`，并在缺失或不安全配置时会被拒绝启动。

### 4. 启动前端

```powershell
cd frontend
npm ci
npm run dev
```

前端默认地址：`http://localhost:5173`，`/api` 请求由 Vite 代理到后端 `8080`。

## 构建与测试

### 后端

```powershell
cd backend
mvn test
mvn package
```

独立数据库迁移验证：

```powershell
cd backend
$env:PHASE2_DB_TEST = "true"
$env:PHASE2_TEST_DB_URL = "jdbc:mysql://localhost:3306/photography_rental_phase2_test_local?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:PHASE2_TEST_DB_USERNAME = "root"
$env:PHASE2_TEST_DB_PASSWORD = "123456"
mvn -B flyway:migrate
mvn -B flyway:migrate
mvn -B -Dtest=DatabaseMigrationIntegrationTest test
```

测试库名必须使用 `photography_rental_phase2_test_` 或 `photography_rental_phase2_ci_` 前缀；测试类会拒绝其他库名，防止误连业务库。

Phase 3 订单详情数据库专项测试必须使用新的独立 schema，例如：

```powershell
cd backend
$env:PHASE3_DB_TEST = "true"
$env:PHASE3_TEST_DB_URL = "jdbc:mysql://localhost:3306/photography_rental_phase3_test_local?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:PHASE3_TEST_DB_USERNAME = "root"
$env:PHASE3_TEST_DB_PASSWORD = "123456"
mvn -B flyway:migrate
mvn -B -Dtest=OrderDetailDatabaseIntegrationTest test
```

Phase 3 测试库名必须使用 `photography_rental_phase3_test_` 或 `photography_rental_phase3_ci_` 前缀。不得复用已有 `photography_rental_phase2_test_20261208_01`（该库包含 `V100`），也不得连接业务库 `photography_rental`。

Phase 4 核心业务数据库测试必须使用新的独立 schema，并执行 `V1 -> V2 -> V3`：

```powershell
cd backend
$env:PHASE4_DB_TEST = "true"
$env:PHASE4_TEST_DB_URL = "jdbc:mysql://localhost:3306/photography_rental_phase4_test_local?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:PHASE4_TEST_DB_USERNAME = "root"
$env:PHASE4_TEST_DB_PASSWORD = "123456"
mvn -B '-Dtest=Phase4BusinessIntegrationTest,Phase4OrderRollbackIntegrationTest' test
```

Phase 4 测试库名必须使用 `photography_rental_phase4_test_` 或 `photography_rental_phase4_ci_` 前缀。测试包含真实并发线程，不能以普通串行测试替代。

### 前端

```powershell
cd frontend
npm ci
npm test
npm run build
```

Playwright 使用 Chromium 执行 21 条浏览器链路（Mock API 测试，所有 `/api` 请求由固定假数据拦截，不连接数据库，并非真实后端联调）：

```powershell
cd frontend
npx playwright install chromium
npm run test:e2e
```

覆盖范围包括登录、器材浏览、创建订单、订单详情、取消待审核订单、管理员登录、管理员订单详情、器材新增/编辑/库存调整、分类新增/编辑/删除，以及未登录和普通用户访问管理页的守卫。失败时保留截图、trace 和页面诊断。

### CI

`.github/workflows/ci.yml` 在推送和 PR 时执行：

- 后端 `mvn -B clean test`
- MySQL 8.0 服务中创建 `photography_rental_phase2_ci_main`、`photography_rental_phase3_ci_main`、`photography_rental_phase4_ci_main`、`photography_rental_phase5_ci_main` 四个独立 schema；每个 schema 迁移两次，分别运行迁移/Mapper、订单详情、Phase 4 业务与回滚、Phase 5 器材和分类集成测试，最后再跑完整 Maven 测试。
- 前端 `npm ci`、单元测试、构建、安装 Chromium、Playwright E2E。
- 上述三个 job 已在远端真实执行并通过（后端单测、MySQL 8.0 隔离库集成、前端单测 + 构建 + Playwright E2E）。
- 当前测试基线：后端 `mvn test` 共 116 用例、0 失败、29 跳过（跳过均为无数据库环境时按设计跳过的集成测试，CI 的隔离 MySQL job 覆盖这部分）；前端单元测试 8/8；Playwright 21/21（Mock API，在 CI 中执行）。真实数据库集成由 CI 覆盖，本机只跑无库路径。

## 部署说明

- 先执行 `npm run build` 生成 `frontend/dist`。
- 后端托管前端时，从 `backend` 目录启动 Spring Boot，`WebConfig` 会托管配置的 `FRONTEND_DIST_DIR`；独立 Nginx 托管前端时不配置该变量。
- `/uploads/**` 映射到配置的 `UPLOAD_DIR`。
- 使用 `prod` profile 启动，并配置 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`、`UPLOAD_DIR`；后端托管前端或启用跨域时再分别配置 `FRONTEND_DIST_DIR`、`CORS_ALLOWED_ORIGINS`。
- 数据库结构由 Flyway `13.13.0` Maven 插件管理，版本脚本位于 `backend/src/main/resources/db/schema`。
- 部署前先在目标环境备份并按 `docs/DATABASE_MIGRATION_GUIDE.md` 执行 `mvn -B flyway:migrate`。
- `V1` 建立基础表，`V2` 增加多态资源字段和人员表，`V3` 增加人员逻辑删除字段；人员演示数据是可选 `V100`，不进入默认迁移路径。
- Flyway 已禁用 clean，未启用自动 baseline；禁止用应用启动流程替代人工确认的迁移。

## 已知限制

- 前端已提供器材详情下单页，以及摄影师、化妆师列表、详情和预约页；所有下单请求统一使用 `resourceType/resourceId/quantity` 格式。
- 前端人员预约管理页已接入后台 CRUD，但图片目前仍通过头像地址录入，暂未接入人员头像上传流程。
- 图片落盘和数据库关联不是跨资源事务；数据库关联失败会补偿删除本次创建的文件，但如果操作系统删除失败，仍会留下孤儿文件并记录错误日志。
- 尚未接入真实支付流程，`PAID` 目前由管理员审批触发。
- 订单详情中的支付状态和归还状态是根据订单状态派生的展示字段；当前数据库没有独立支付流水或归还状态字段，取消订单无法还原取消前是否已支付。
- 收入趋势统计的是“近 7 天创建且已完成订单”的租金及服务费 `total_amount - discount_amount`，按订单 `created_at` 筛选，排除押金；它不是经过支付、退款或押金流水核对的真实现金收入。订单的 `actual_amount` 是下单时租金加押金的应付口径，不是已核实实付。
- 没有管理员用户管理页面，仅提供用户分页查询接口。
- 前端已做两级按需引入（echarts 组件与 Element Plus 组件/样式），业务入口压到 13.8 KB；剩余最大 chunk 是 `vendor-echarts`（551 KB）与 `vendor-element-plus`（385 KB），后续可用路由级懒加载再拆。
- `sys_config` 表已纳入基础 schema，但当前 Java 业务代码尚未读取该表。

## 前端路由

| 页面 | 路由 |
| --- | --- |
| 账户中心（我的订单 / 收藏 / 收货地址 / 账户资料） / 订单详情 | `/orders`、`/orders/:id` |
| 管理端订单 / 订单详情 | `/admin/orders`、`/admin/orders/:id` |
| 摄影师列表 / 详情 | `/photographers`、`/photographers/:id` |
| 化妆师列表 / 详情 | `/makeup-artists`、`/makeup-artists/:id` |
| 摄影师后台管理 | `/admin/photographers` |
| 化妆师后台管理 | `/admin/makeup-artists` |

## 许可证

项目源代码采用 [MIT License](LICENSE) 发布。项目中的图片素材**不在 MIT 范围内**，
各自遵循独立许可，其中 Wikimedia Commons 素材（CC BY-SA 4.0）要求保留署名；
完整署名与许可说明见 [docs/IMAGE_LICENSES.md](docs/IMAGE_LICENSES.md)。

## 安全注意事项

- 生产环境必须通过 `JWT_SECRET` 环境变量注入**全新的随机密钥**（至少 32 字节随机数据，
  例如 `openssl rand -base64 48` 生成）；请勿复用任何曾出现在历史版本或文档中的示例值。
- `JWT_SECRET`、`DB_PASSWORD` 等凭据只通过环境变量注入，禁止写入任何提交文件。
- 使用 `prod` profile 启动时，`ProductionConfigurationValidator` 会拒绝开发默认密钥与
  开发默认数据库密码，缺失必需环境变量时应用拒绝启动。
- 开发 profile 不提供数据库口令默认值：本地必须先设置 `DB_PASSWORD` 环境变量（或使用
  `.env`），缺失时数据库连接直接失败，避免把示例口令带进任何真实环境。
