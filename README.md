# 摄影装备租赁管理系统

## 项目概述

**摄影装备租赁管理系统** 是一套前后端分离的 Web 应用，面向摄影器材租赁业务，提供器材展示、在线预订、订单审批、后台管理、维保记录、数据统计及图片上传等功能。

- **后端**：Spring Boot 3.2.5（Java 17）
- **前端**：Vue 3 + Vite + Element Plus
- **数据库**：MySQL
- **缓存**：Redis
- **认证**：JWT（24 小时有效期）
- **部署模式**：支持前端打包后由后端静态资源服务统一提供（WebConfig 映射 `frontend/dist`）

---

## 技术栈

### 后端
| 组件 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.2.5 | 应用框架 |
| MyBatis-Plus | 3.5.5 | ORM / 数据访问 |
| Spring Security | — | 安全认证 |
| JWT (jjwt) | 0.12.3 | 无状态 Token 认证 |
| Spring Data Redis | — | 缓存 |
| Lombok | — | 代码简化 |
| MySQL Connector | — | 数据库驱动 |
| Validation | — | 参数校验 |

### 前端
| 组件 | 版本 | 用途 |
|------|------|------|
| Vue | 3.5.40 | 框架 |
| Vite | 8.2.0 | 构建工具 |
| Element Plus | 2.14.4 | UI 组件库 |
| Pinia | 4.0.3 | 状态管理 |
| Vue Router | 5.2.0 | 路由 |
| Axios | 1.19.0 | HTTP 请求 |
| ECharts + Vue-ECharts | 6.x / 8.x | 数据可视化 |

---

## 项目结构

```
Spring_Photography_Rental/
├── backend/                          # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/java/com/photography/rental/
│       ├── PhotographyRentalApplication.java   # 启动类
│       ├── common/                         # 通用组件
│       │   ├── Result.java                 # 统一响应封装
│       │   ├── BusinessException.java      # 业务异常
│       │   ├── GlobalExceptionHandler.java # 全局异常处理
│       │   ├── JwtUtils.java               # JWT 工具类
│       │   ├── JwtAuthenticationFilter.java # JWT 过滤器
│       │   └── SecurityContextHelper.java  # Security 上下文助手
│       ├── config/                         # 配置类
│       │   ├── SecurityConfig.java         # 安全配置（JWT 过滤器链 + CORS）
│       │   ├── WebConfig.java              # 静态资源映射（uploads + frontend/dist）
│       │   ├── MybatisPlusConfig.java      # MyBatis-Plus 配置（分页插件）
│       │   ├── RedisConfig.java            # Redis 配置
│       │   └── MetaObjectHandlerConfig.java # 字段自动填充处理器
│       ├── controller/                     # 控制器
│       │   ├── AuthController.java         # 登录/注册
│       │   ├── EquipmentController.java    # 器材浏览
│       │   ├── CategoryController.java     # 分类管理
│       │   ├── OrderController.java        # 订单操作
│       │   ├── AdminController.java        # 后台管理接口（含器材图片更新）
│       │   ├── FileUploadController.java   # 文件上传（关联器材 + 双写图片表）
│       │   ├── MaintenanceRecordController.java # 维保记录管理
│       │   └── UserController.java         # 用户信息
│       ├── dto/                            # 数据传输对象
│       │   ├── LoginRequest.java
│       │   ├── LoginResponse.java
│       │   └── OrderRequest.java
│       ├── entity/                         # 实体类
│       │   ├── User.java                   # 用户
│       │   ├── Equipment.java              # 器材
│       │   ├── EquipmentImage.java         # 器材图片（独立表）
│       │   ├── Category.java               # 分类
│       │   ├── Order.java                  # 订单
│       │   ├── OrderItem.java              # 订单明细
│       │   ├── Schedule.java               # 档期
│       │   └── MaintenanceRecord.java      # 维保记录
│       ├── mapper/                         # MyBatis Mapper 接口
│       │   ├── UserMapper.java
│       │   ├── EquipmentMapper.java
│       │   ├── EquipmentImageMapper.java
│       │   ├── CategoryMapper.java
│       │   ├── OrderMapper.java
│       │   ├── OrderItemMapper.java
│       │   ├── ScheduleMapper.java
│       │   └── MaintenanceRecordMapper.java
│       └── service/                        # 服务层
│           ├── UserService.java
│           ├── EquipmentService.java
│           ├── CategoryService.java
│           ├── OrderService.java
│           ├── OrderItemService.java
│           ├── ScheduleService.java
│           └── MaintenanceRecordService.java
│
├── backend/src/main/resources/
│   └── application.yml                     # 应用配置（端口/数据库/Redis/JWT/上传）
│
├── uploads/                                # 上传文件存储目录（运行时生成）
│
└── frontend/                               # Vue 3 前端
    ├── package.json
    ├── vite.config.js                      # Vite 配置（含 /api 和 /uploads 代理）
    └── src/
        ├── main.js                         # 入口文件
        ├── App.vue
        ├── style.css
        ├── api/
        │   ├── index.js                    # API 接口汇总（含维保、上传）
        │   └── request.js                  # Axios 封装（拦截器）
        ├── router/
        │   └── index.js                    # 路由配置 + 守卫
        ├── store/
        │   └── user.js                     # Pinia 用户状态（token/role）
        └── views/
            ├── Home.vue                    # 首页（器材展示）
            ├── Login.vue                   # 登录页
            ├── Layout.vue                  # 全局布局（导航栏）
            ├── Equipment.vue               # 器材列表/搜索
            ├── EquipmentDetail.vue         # 器材详情 + 预订
            ├── Orders.vue                  # 我的订单
            └── admin/
                ├── Dashboard.vue           # 管理后台首页（统计卡片 + 最近订单）
                ├── EquipmentManage.vue     # 器材管理（含图片上传）
                ├── OrderManage.vue         # 订单审批
                ├── MaintenanceManage.vue   # 维保记录管理
                └── Charts.vue              # 数据统计图表（深色主题）
```

---

## 核心功能模块

### 1. 认证与授权
- 用户注册 / 登录，返回 JWT Token
- Token 存储在 localStorage，前端请求时通过 `Authorization: Bearer` 头传递
- `JwtAuthenticationFilter` 在每次请求中解析 Token，设置 SecurityContext
- **权限分级**：
  - 公开接口：登录、注册、器材浏览、分类查询、静态资源、上传图片访问
  - 需登录：创建订单、查看我的订单
  - 需 ADMIN 角色：所有 `/api/admin/**` 接口、`/api/upload` 接口、订单审批

### 2. 器材管理
- 按分类浏览、关键词搜索
- 器材详情：图片、价格、库存、状态
- 状态枚举：`ON_SALE` / `OFF_SALE` / `MAINTENANCE`
- 后台支持器材图片上传（关联器材ID，双写 equipment_image 表和 equipment.images JSON 字段）

### 3. 订单系统（核心流程）
```
创建订单 → 管理员审批 → 支付 → 租赁中 → 归还完成
    ↓
   取消（用户/管理员拒绝）
```
- **档期冲突校验**：`ScheduleService` 在下单时检查所选时段是否与其他订单冲突
- 事务保护：创建订单（扣库存+建档期）在一个 `@Transactional` 中完成
- 订单号格式：`PHR{timestamp}{4位随机数}`

### 4. 维保记录管理
- 记录器材的损坏、维修、巡检等维保信息
- 状态流转：`PENDING`（待处理）→ `IN_PROGRESS`（进行中）→ `COMPLETED`（已完成）
- 支持按器材筛选、按状态筛选
- 字段：器材ID、类型、描述、费用、状态、创建人、创建时间

### 5. 文件上传
- 仅 ADMIN 角色可上传
- 上传时必须指定 `equipmentId`，图片自动关联到对应器材
- 上传后同时写入 `equipment_image` 表（含 sort 排序）和更新 `equipment.images` JSON 数组
- 支持格式：jpg / jpeg / png / gif
- 文件通过 UUID 重命名，避免覆盖
- 上传目录：`{user.dir}/uploads/`，通过 `WebConfig` 映射为 `/uploads/**` 可直接访问

### 6. 后台管理
- **数据看板**：器材总数、订单总数、用户总数、待审核订单数、最近订单
- **器材管理**：列表、状态切换（上架/下架/维修）、图片上传
- **订单管理**：审批通过/拒绝
- **维保管理**：创建维保记录、状态流转、筛选查询
- **数据图表**：收入趋势（近7天）、热门器材 Top5、订单状态分布（深色主题 ECharts）

---

## 数据模型（ER 概要）

| 表 | 主要字段 | 关联 |
|----|---------|------|
| `user` | id, username, password, real_name, phone, email, role, status | — |
| `category` | id, name, icon, sort | 1→N equipment |
| `equipment` | id, category_id, name, brand, model, daily_price, deposit, stock, available_stock, status, images(JSON) | N→1 category, 1→N order_item/schedule |
| `equipment_image` | id, equipment_id, image_url | N→1 equipment |
| `order` | id, order_no, user_id, total_amount, deposit_amount, actual_amount, status, start_time, end_time | N→1 user, 1→N order_item/schedule |
| `order_item` | id, order_id, equipment_id, equipment_name, daily_price, deposit, quantity, subtotal | N→1 order, N→1 equipment |
| `schedule` | id, equipment_id, order_id, start_time, end_time, status | N→1 equipment, N→1 order |
| `maintenance_record` | id, equipment_id, type, description, cost, status, created_by | N→1 equipment |

---

## 配置要点

```yaml
# application.yml 关键配置
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/photography_rental
    username: root
    password: 123456
  data:
    redis:
      host: localhost
      port: 6379

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true    # 自动下划线→驼峰
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 开发期打印 SQL
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deleted          # 逻辑删除字段

app:
  jwt:
    secret: [REMOVED-JWT-SECRET]...  # 注意：生产环境需换更强密钥
    expiration: 86400000                  # 24 小时
  upload:
    path: ../uploads/                      # 上传目录配置（注：当前 FileUploadController 与 WebConfig 实际使用 user.dir/uploads/）
```

### 静态资源映射（WebConfig）
- `/uploads/**` → `file:{user.dir}/uploads/`（上传图片访问）
- `/**` → `file:{user.dir}/frontend/dist/`（前端打包后统一部署）

### 前端代理（vite.config.js）
- `/api` → `http://localhost:8080`
- `/uploads` → `http://localhost:8080`

---

## 安全注意事项

1. **JWT 密钥**：当前使用固定字符串，生产环境应通过环境变量注入，且密钥强度需 ≥ 256 位
2. **密码存储**：已使用 BCrypt 加密，符合规范
3. **UserDetailsService 待实现**：`SecurityConfig` 中认证管理器当前抛出 `UnsupportedOperationException`，登录流程实际依赖自定义逻辑（`UserService.login`），建议补齐 `UserDetailsService` 接入
4. **CORS**：当前使用 `allowedOriginPatterns("*")` + `allowCredentials(true)`，开发方便但生产环境需按实际域名配置
5. **SQL 注入风险**：`getUserOrders` 中 `.last("LIMIT " + ...)` 直接拼接参数（虽为 int 类型风险较低），建议改用 MyBatis-Plus 分页插件
6. **文件上传**：已做扩展名白名单校验，但缺少文件大小限制和文件内容魔数校验，建议补充
7. **上传路径一致性**：`application.yml` 中 `app.upload.path` 配置为 `../uploads/`，但 `FileUploadController` 和 `WebConfig` 实际硬编码使用 `{user.dir}/uploads/`，配置项已失效，需统一

---

## 运行方式

### 后端
```powershell
cd backend
mvn spring-boot:run
# 或先 mvn package 后 java -jar target/rental-1.0.0.jar
```

### 前端
```powershell
cd frontend
npm install
npm run dev
# 访问 http://localhost:5173
```

---

## 待完善事项

| 优先级 | 事项 | 说明 |
|--------|------|------|
| 🔴 高 | 统一上传路径配置 | `application.yml` 的 `app.upload.path` 与代码中硬编码的 `{user.dir}/uploads/` 不一致，配置项已失效 |
| 🔴 高 | 补齐 `UserDetailsService` | 当前 SecurityConfig 未接入真实用户查询 |
| 🔴 高 | 文件上传加事务 | `FileUploadController` 写 equipment_image 表和更新 equipment.images 不在同一事务，第二步失败会数据不一致 |
| 🟡 中 | SQL 注入修复 | `getUserOrders` LIMIT 参数拼接，改用 MyBatis-Plus 分页插件 |
| 🟡 中 | JWT 密钥外部化 | 改用环境变量，提升安全性 |
| 🟡 中 | 维保状态流转校验 | `updateStatus` 未校验状态合法性（如不能从 COMPLETED 改回 PENDING） |
| 🟡 中 | 维保记录 createdBy 自动填充 | 当前依赖前端传入，应从 SecurityContext 获取当前用户 |
| 🟡 中 | CORS 生产环境收紧 | 当前 `allowedOriginPatterns("*")`，生产应限制具体域名 |
| 🟢 低 | 订单状态机完善 | `OVERDUE` 状态目前无自动触发逻辑 |
| 🟢 低 | 文件上传安全增强 | 增加文件大小限制、文件内容魔数校验 |
| 🟢 低 | 前端路由守卫增强 | 当前未校验 `requiresAdmin` 的 role 字段 |

---

## 更新日志

### 2026-08-31

**后端新增**
- 新增 `WebConfig.java`：静态资源映射，`/uploads/**` 映射本地上传目录，`/**` 映射 `frontend/dist` 支持前后端统一部署
- 新增 `MaintenanceRecordController.java`：维保记录列表、创建、状态更新接口
- 新增 `MaintenanceRecordService.java`：维保业务逻辑（按器材查询、创建、状态更新）
- 新增 `MaintenanceRecordMapper.java`、`MaintenanceRecord.java` 实体类

**后端增强**
- `FileUploadController` 重构：上传需指定 `equipmentId`，上传后双写 equipment_image 表和 equipment.images JSON 字段；修复 png 扩展名校验缺少点号的 bug
- `AdminController` 新增 `PUT /api/admin/equipment/images/{id}` 接口，支持更新器材图片 JSON
- `SecurityConfig`：CORS 改为 `allowedOriginPatterns("*")`；新增静态资源白名单；`/api/upload` 加入 ADMIN 权限控制
- `application.yml`：upload path 调整为 `../uploads/`（注：代码实际未使用此配置）

**前端新增**
- 新增 `MaintenanceManage.vue`：维保记录管理页面（列表、状态筛选、新建弹窗、状态流转操作）
- 路由新增 `/admin/maintenance`
- API 新增维保相关接口（getMaintenanceList、createMaintenanceRecord、updateMaintenanceStatus）和 uploadImage

**前端增强**
- `EquipmentManage.vue`：新增图片上传功能（选择器材 → 选择文件 → 上传），深色主题弹窗样式
- `Charts.vue`：全面深色主题美化（ECharts 配色、卡片、表格），移除 debug console.log
- `Layout.vue`：顶部导航新增"维保管理"和"数据图表"快捷入口
- `vite.config.js`：新增 `/uploads` 代理

**已修复 Bug**
- FileUploadController 中 png 扩展名校验 `equalsIgnoreCase("png")` 缺少点号，导致 png 文件被拒绝 → 已修复为 `.png`

