# 摄影装备租赁管理系统 — 项目分析

## 项目概述

**摄影装备租赁管理系统** 是一套前后端分离的 Web 应用，面向摄影器材租赁业务，提供器材展示、在线预订、订单审批、后台管理及数据统计等功能。

- **后端**：Spring Boot 3.2.5（Java 17）
- **前端**：Vue 3 + Vite + Element Plus
- **数据库**：MySQL
- **缓存**：Redis
- **认证**：JWT（24 小时有效期）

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
│       │   ├── SecurityConfig.java         # 安全配置（JWT 过滤器链）
│       │   ├── MybatisPlusConfig.java      # MyBatis-Plus 配置（自动填充）
│       │   ├── RedisConfig.java            # Redis 配置
│       │   └── MetaObjectHandler.java      # 字段自动填充处理器
│       ├── controller/                     # 控制器
│       │   ├── AuthController.java         # 登录/注册
│       │   ├── EquipmentController.java    # 器材浏览
│       │   ├── CategoryController.java     # 分类管理
│       │   ├── OrderController.java        # 订单操作
│       │   ├── AdminController.java        # 后台管理接口
│       │   └── UserController.java         # 用户信息
│       ├── dto/                            # 数据传输对象
│       │   ├── LoginRequest.java
│       │   ├── LoginResponse.java
│       │   └── OrderRequest.java
│       ├── entity/                         # 实体类
│       │   ├── User.java                   # 用户
│       │   ├── Equipment.java              # 器材
│       │   ├── EquipmentImage.java         # 器材图片
│       │   ├── Category.java               # 分类
│       │   ├── Order.java                  # 订单
│       │   ├── OrderItem.java              # 订单明细
│       │   ├── Schedule.java               # 档期
│       │   └── MaintenanceRecord.java      # 维修记录
│       ├── mapper/                         # MyBatis Mapper 接口
│       └── service/                        # 服务层
│           ├── UserService.java
│           ├── EquipmentService.java
│           ├── CategoryService.java
│           ├── OrderService.java
│           ├── OrderItemService.java
│           └── ScheduleService.java
│
├── backend/src/main/resources/
│   └── application.yml                     # 应用配置（端口/数据库/Redis/JWT）
│
└── frontend/                               # Vue 3 前端
    ├── package.json
    └── src/
        ├── main.js                         # 入口文件
        ├── App.vue
        ├── style.css
        ├── api/
        │   ├── index.js                    # API 接口汇总
        │   └── request.js                  # Axios 封装（拦截器）
        ├── router/
        │   └── index.js                    # 路由配置 + 守卫
        ├── store/
        │   └── user.js                     # Pinia 用户状态（token/role）
        └── views/
            ├── Home.vue                    # 首页（器材展示）
            ├── Login.vue                   # 登录页
            ├── Equipment.vue               # 器材列表/搜索
            ├── EquipmentDetail.vue         # 器材详情 + 预订
            ├── Orders.vue                  # 我的订单
            └── admin/
                ├── Dashboard.vue           # 管理后台首页（统计卡片）
                ├── EquipmentManage.vue     # 器材管理
                ├── OrderManage.vue         # 订单审批
                └── Charts.vue              # 数据统计图表
```

---

## 核心功能模块

### 1. 认证与授权
- 用户注册 / 登录，返回 JWT Token
- Token 存储在 localStorage，前端请求时通过 `Authorization: Bearer` 头传递
- `JwtAuthenticationFilter` 在每次请求中解析 Token，设置 SecurityContext
- **权限分级**：
  - 公开接口：登录、注册、器材浏览、分类查询
  - 需登录：创建订单、查看我的订单
  - 需 ADMIN 角色：所有 `/api/admin/**` 接口、订单审批

### 2. 器材管理
- 按分类浏览、关键词搜索
- 器材详情：图片、价格、库存、状态
- 状态枚举：`ON_SALE` / `OFF_SALE` / `MAINTENANCE`

### 3. 订单系统（核心流程）
```
创建订单 → 管理员审批 → 支付 → 租赁中 → 归还完成
    ↓
   取消（用户/管理员拒绝）
```
- **档期冲突校验**：`ScheduleService` 在下单时检查所选时段是否与其他订单冲突
- 事务保护：创建订单（扣库存+建档期）在一个 `@Transactional` 中完成
- 订单号格式：`PHR{timestamp}{4位随机数}`

### 4. 后台管理
- **数据看板**：器材总数、订单总数、用户总数、待审核订单数
- **器材管理**：列表、状态切换（上架/下架/维修）
- **订单管理**：审批通过/拒绝
- **数据图表**：收入趋势（近7天）、热门器材 Top5、订单状态分布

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
    path: ./uploads/                      # 文件上传目录
```

---

## 安全注意事项

1. **JWT 密钥**：当前使用固定字符串，生产环境应通过环境变量注入，且密钥强度需 ≥ 256 位
2. **密码存储**：已使用 BCrypt 加密，符合规范
3. **UserDetailsService 待实现**：`SecurityConfig` 中认证管理器当前抛出 `UnsupportedOperationException`，登录流程实际依赖自定义逻辑（`UserService.login`），建议补齐 `UserDetailsService` 接入
4. **CORS**：仅允许 `localhost:5173` 和 `localhost:3000`，生产环境需按实际域名配置
5. **SQL 注入风险**：`getUserOrders` 中 `last("LIMIT " + page + "," + size)` 直接拼接参数，建议改用 MyBatis-Plus 分页插件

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
| 🔴 高 | 补齐 `UserDetailsService` | 当前 SecurityConfig 未接入真实用户查询 |
| 🔴 高 | SQL 注入修复 | `getUserOrders` LIMIT 参数拼接 |
| 🟡 中 | JWT 密钥外部化 | 改用环境变量，提升安全性 |
| 🟡 中 | 订单状态机完善 | `OVERDUE` 状态目前无自动触发逻辑 |
| 🟢 低 | 文件上传安全校验 | `uploads/` 路径需做文件类型/大小限制 |
| 🟢 低 | 前端路由守卫增强 | 当前未校验 `requiresAdmin` 的 role 字段 |

