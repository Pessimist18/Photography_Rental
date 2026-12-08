# 摄影装备租赁管理系统

面向摄影器材租赁场景的前后端分离 Web 应用，覆盖器材展示、在线预订、订单审批、租赁状态流转、维保记录、数据统计和图片上传。

## 技术栈

### 后端

| 组件 | 版本 / 说明 |
| --- | --- |
| Java | 17 |
| Spring Boot | 3.2.5 |
| Spring Security + JWT | 无状态认证与角色鉴权 |
| MyBatis-Plus | 3.5.5，ORM 与分页插件 |
| MySQL | 业务数据存储 |
| Redis | 预留缓存基础设施 |
| Validation | 请求参数校验 |
| JUnit 5 + Mockito | 单元测试 |

### 前端

| 组件 | 版本 / 说明 |
| --- | --- |
| Vue | 3.5 |
| Vite | 8.x |
| Element Plus | UI 组件库 |
| Pinia | 登录状态与角色状态 |
| Vue Router | 路由与管理员守卫 |
| Axios | API 请求封装 |
| ECharts | 收入、热门器材、订单状态图表 |

## 核心功能

### 用户端

- 注册、登录、JWT 身份认证
- 器材分类浏览、关键词搜索、详情查看
- 按租赁时间创建订单：器材按时段占用总量校验多库存，摄影师/化妆师按独占档期校验
- 查看个人订单、取消待审核订单、归还租赁器材
- 用户订单支持状态筛选和分页

### 管理端

- 数据看板：器材数、订单数、用户数、待审核订单数、最近订单
- 器材管理：分页搜索、上架、下架、维修状态切换
- 器材图片上传：JPG / PNG / GIF，大小与文件头校验
- 订单管理：分页筛选、审批通过、拒绝并释放档期
- 维保管理：分页筛选、新建记录、状态流转
- 数据图表：近 7 天收入趋势、热门器材 Top 5、订单状态分布

## 业务规则

### 订单状态

```text
PENDING -> PAID -> RENTING -> COMPLETED
   |         |         |
   |         |         +-> OVERDUE -> COMPLETED
   |         +-> CANCELLED（租赁开始前）
   +-> CANCELLED
```

- 创建订单时在同一事务内完成资源校验、建单、订单明细和档期创建。
- 器材档期按 `quantity` 汇总占用数量，校验公式为：`已占用总数 + 本次数量 <= availableStock`；允许时段重叠，只要库存未耗尽。
- 摄影师、化妆师是独占资源，同一 `resourceType + resourceId` 在目标时段存在 `BOOKED / ACTIVE` 重叠档期时直接拒绝。
- 重叠判断统一使用：`start_time < 目标结束时间 AND end_time > 目标开始时间`。
- `availableStock` 作为时段容量上限使用，不再在下单时直接递减；取消/归还通过档期状态变化释放时段占用。
- 定时任务将到期的 `PAID` 订单转为 `RENTING` 或 `OVERDUE`，并将档期从 `BOOKED` 转为 `ACTIVE`。
- 租赁开始后的已支付订单不能由用户直接取消。

### 权限

- 公开接口：登录、注册、分类和器材浏览、上传图片访问。
- 登录接口：订单创建、个人订单、用户信息。
- 管理员接口：`/api/admin/**`、`/api/upload`。
- JWT 请求会重新查询用户状态和角色，禁用用户的旧 Token 不再生效。

## 项目结构

```text
Spring_Photography_Rental/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/photography/rental/
│       │   ├── common/       # 响应、异常、JWT、分页、图片校验
│       │   ├── config/       # Security、Web、MyBatis-Plus、Redis
│       │   ├── controller/   # REST 控制器
│       │   ├── dto/          # 请求与响应 DTO
│       │   ├── entity/       # 数据库实体
│       │   ├── mapper/       # MyBatis-Plus Mapper
│       │   └── service/      # 业务服务
│       ├── main/resources/application.yml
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
├── .github/workflows/ci.yml  # 后端测试 + 前端构建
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

## 后端接口概览

| 模块 | 路径 |
| --- | --- |
| 认证 | `/api/auth/login`、`/api/auth/register` |
| 用户 | `/api/user/info` |
| 分类 | `/api/categories/list` |
| 器材 | `/api/equipment/list`、`/api/equipment/{id}` |
| 摄影师 | `/api/photographers/list`、`/api/photographers/{id}` |
| 化妆师 | `/api/makeup-artists/list`、`/api/makeup-artists/{id}` |
| 订单 | `/api/orders/create`、`/api/orders/my`、`/api/orders/cancel/{id}`、`/api/orders/complete/{id}` |
| 后台看板 | `/api/admin/dashboard` |
| 后台器材 | `/api/admin/equipment/list`、`/api/admin/equipment/status/{id}` |
| 后台摄影师 | `/api/admin/photographers/list`、`POST/PUT/DELETE /api/admin/photographers` |
| 后台化妆师 | `/api/admin/makeup-artists/list`、`POST/PUT/DELETE /api/admin/makeup-artists` |
| 后台订单 | `/api/admin/orders/list`、`/api/admin/orders/approve/{id}`、`/api/admin/orders/reject/{id}` |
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

## 环境变量

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `JWT_SECRET` | 无，必须设置 | JWT 签名密钥，至少 32 字节 |
| `JWT_EXPIRATION_MS` | `86400000` | Token 有效期，默认 24 小时 |
| `DB_URL` | 本地 `photography_rental` | MySQL JDBC 地址 |
| `DB_USERNAME` | `root` | MySQL 用户名 |
| `DB_PASSWORD` | `123456` | MySQL 密码 |
| `REDIS_HOST` | `localhost` | Redis 地址 |
| `REDIS_PORT` | `6379` | Redis 端口 |
| `REDIS_PASSWORD` | 空 | Redis 密码 |
| `REDIS_DATABASE` | `0` | Redis 数据库编号 |
| `UPLOAD_DIR` | `../uploads/` | 相对 `backend` 工作目录的上传目录 |
| `UPLOAD_MAX_FILE_SIZE` | `5MB` | 单文件大小限制 |
| `UPLOAD_MAX_REQUEST_SIZE` | `6MB` | 上传请求大小限制 |
| `FRONTEND_DIST_DIR` | `../frontend/dist/` | 后端托管的前端构建目录 |
| `ORDER_STATUS_REFRESH_INTERVAL` | `60000` | 订单状态刷新间隔，单位毫秒 |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173,http://127.0.0.1:5174` | 允许的前端来源，多个值用逗号分隔 |

## 本地运行

### 1. 启动后端

```powershell
cd backend
$env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes"
mvn spring-boot:run
```

后端默认地址：`http://localhost:8080`

### 2. 启动前端

```powershell
cd frontend
npm ci
npm run dev
```

前端默认地址：`http://localhost:5173`

## 构建与测试

### 后端

```powershell
cd backend
mvn test
mvn package
```

### 前端

```powershell
cd frontend
npm run build
```

### CI

`.github/workflows/ci.yml` 在推送和 PR 时执行：

- 后端 `mvn -B test`
- 前端 `npm ci && npm run build`

## 部署说明

- 先执行 `npm run build` 生成 `frontend/dist`。
- 从 `backend` 目录启动 Spring Boot 后，`WebConfig` 会托管配置的 `FRONTEND_DIST_DIR`。
- `/uploads/**` 映射到配置的 `UPLOAD_DIR`。
- 生产环境必须配置 `JWT_SECRET`、数据库凭据、CORS 来源和上传目录。
- 除本次资源预约迁移脚本外，当前没有提交完整数据库建表脚本，部署前仍需准备基础 MySQL 表结构。
- 本次资源预约改造需要执行 `backend/src/main/resources/db/migration/20261208_resource_booking.sql`，包含字段回填、人员表创建和旧库存语义修正。
- 如需初始化摄影师、化妆师演示数据，可执行 `backend/src/main/resources/db/seed/20261208_personnel_seed.sql`；脚本使用同名检查，可重复执行。

## 已知限制

- 前端已提供器材详情下单页，以及摄影师、化妆师列表、详情和预约页；所有下单请求统一使用 `resourceType/resourceId/quantity` 格式。
- 前端人员预约管理页已接入后台 CRUD，但图片目前仍通过头像地址录入，暂未接入人员头像上传流程。
- 图片文件落盘和数据库关联不是跨资源事务；数据库失败时可能留下孤立文件。
- 尚未接入真实支付流程，`PAID` 目前由管理员审批触发。
- 没有管理员用户管理页面，仅提供用户分页查询接口。
- 前端主包和图表包仍然偏大，后续可以通过路由懒加载和图表按需引入继续优化。

## 前端路由

| 页面 | 路由 |
| --- | --- |
| 摄影师列表 / 详情 | `/photographers`、`/photographers/:id` |
| 化妆师列表 / 详情 | `/makeup-artists`、`/makeup-artists/:id` |
| 摄影师后台管理 | `/admin/photographers` |
| 化妆师后台管理 | `/admin/makeup-artists` |
