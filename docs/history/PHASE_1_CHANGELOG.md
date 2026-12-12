# Phase 1 后端基础质量修复变更记录

日期：2026-12-08（Asia/Shanghai）

范围：修复生产 SPA 路由、统一 HTTP 错误契约、完善注册校验、复核 JWT/权限体系、兼容前端错误提示并补自动化测试。本阶段未做大规模架构重构，未自动提交 Git。

## 1. 修复结果

- 生产 SPA history 路由可直接访问并刷新：`/`、`/home`、`/equipment`、`/admin/orders` 回退到 `index.html`。
- `/index.html`、`/assets/**`、`/uploads/**` 与 API 路径按不同规则处理，未知 API 不会被转发到 SPA。
- 未登录访问 `/api/admin/dashboard` 返回 HTTP 401 JSON；普通用户访问管理员接口返回 HTTP 403 JSON。
- 业务异常、参数校验、数据库约束、未知异常、JWT 无效/过期、未登录和无权限使用统一 Result JSON。
- 注册接口改用独立 DTO，空用户名、空密码、非法邮箱和非法手机号均返回 HTTP 400。
- 新注册用户固定为 `USER`、状态正常，密码使用 BCrypt；重复用户名返回 HTTP 409。
- JWT 角色权限以数据库当前用户权限为准，用户禁用后旧 Token 不再可用。
- 前端 Axios 拦截器统一处理 401/403/409/500，并通过 `handled` 标记避免页面重复弹错。

## 2. 修改文件及作用

### 后端

| 文件 | 作用 |
| --- | --- |
| `backend/src/main/java/com/photography/rental/common/Result.java` | 保留 `code/message/data` 兼容结构，新增 `timestamp`。 |
| `backend/src/main/java/com/photography/rental/common/GlobalExceptionHandler.java` | 使用 `ResponseEntity` 返回匹配 HTTP 状态码，覆盖业务异常、参数校验、数据库约束、404、405 和未知异常。 |
| `backend/src/main/java/com/photography/rental/common/RestAuthenticationEntryPoint.java` | 统一 401 JSON 响应，支持 Token 无效、过期和账号禁用提示。 |
| `backend/src/main/java/com/photography/rental/common/RestAccessDeniedHandler.java` | 统一 403 JSON 响应。 |
| `backend/src/main/java/com/photography/rental/common/JwtUtils.java` | 使用 JJWT 0.12 API 解析 Token，暴露 `parseToken()`，统一 UTF-8 密钥处理。 |
| `backend/src/main/java/com/photography/rental/common/JwtAuthenticationFilter.java` | 无效/过期 Token 直接返回 401，禁用用户拒绝认证，角色从数据库用户重新加载。 |
| `backend/src/main/java/com/photography/rental/config/SecurityConfig.java` | 无状态 Session，区分公开 API、认证 API、管理员 API 和前端页面请求。 |
| `backend/src/main/java/com/photography/rental/config/WebConfig.java` | 明确映射 `/assets/**`、`/index.html` 和前端根级静态文件。 |
| `backend/src/main/java/com/photography/rental/config/SpaFallbackFilter.java` | 前端 GET/HEAD 历史路由回退到 `index.html`，排除 API、上传、静态资源和 error 路径。 |
| `backend/src/main/java/com/photography/rental/dto/RegisterRequest.java` | 独立注册 DTO，校验用户名、密码、邮箱、手机号并去除首尾空格。 |
| `backend/src/main/java/com/photography/rental/controller/AuthController.java` | 注册接口改收 `RegisterRequest` 并保留 `@Valid`。 |
| `backend/src/main/java/com/photography/rental/service/UserService.java` | Service 二次校验、BCrypt、默认 USER、重复用户名 409。 |
| `backend/src/main/java/com/photography/rental/controller/AdminController.java` | 器材不存在等直接返回 `Result.error` 的路径改为业务异常，确保真实 HTTP 状态码。 |
| `backend/src/main/java/com/photography/rental/controller/EquipmentController.java` | 器材详情不存在改为 404 业务异常。 |
| `backend/src/main/java/com/photography/rental/controller/PhotographerController.java` | 摄影师详情不存在改为 404 业务异常。 |
| `backend/src/main/java/com/photography/rental/controller/MakeupArtistController.java` | 化妆师详情不存在改为 404 业务异常。 |
| `backend/src/main/java/com/photography/rental/controller/UserController.java` | 未登录和用户不存在改为 401/404 业务异常。 |
| `backend/src/main/java/com/photography/rental/controller/FileUploadController.java` | 上传参数错误改为 400，目录/保存失败改为 500，并避免把文件异常细节返回客户端。 |
| `backend/src/main/java/com/photography/rental/service/OrderService.java` | 时间参数错误改为 400，状态冲突和档期/订单状态冲突改为 409。 |
| `backend/src/main/resources/application.yml` | 开启无处理器时抛异常，确保未知 API 走统一 404 JSON。 |

### 后端测试

| 文件 | 作用 |
| --- | --- |
| `backend/src/test/java/com/photography/rental/dto/RegisterRequestValidationTest.java` | 注册 DTO 字段校验、去空格和默认角色测试。 |
| `backend/src/test/java/com/photography/rental/controller/AuthControllerValidationTest.java` | 注册 Controller 参数校验和 HTTP 400 契约测试。 |
| `backend/src/test/java/com/photography/rental/service/UserServiceTest.java` | BCrypt、默认 USER、重复用户名 409、空密码拒绝测试。 |
| `backend/src/test/java/com/photography/rental/common/JwtUtilsTest.java` | 有效、无效、过期 Token 和 claims 读取测试。 |
| `backend/src/test/java/com/photography/rental/common/GlobalExceptionHandlerTest.java` | 业务异常、数据库约束、未知异常 HTTP 状态码测试。 |
| `backend/src/test/java/com/photography/rental/config/SpaFallbackFilterTest.java` | SPA 路由、API 路由和静态资源分流测试。 |
| `backend/src/test/java/com/photography/rental/config/SecurityIntegrationTest.java` | 匿名、普通用户、管理员、无效/过期/禁用 Token、SPA 历史和未知 API 集成测试。 |

### 前端

| 文件 | 作用 |
| --- | --- |
| `frontend/src/api/requestError.js` | 统一错误消息、认证请求识别和重复提示标记工具。 |
| `frontend/src/api/request.js` | Axios 拦截器统一处理 401/403/404/409/500 和无网络响应。 |
| `frontend/src/store/user.js` | 监听 `auth-expired` 并清理 Pinia 登录状态。 |
| `frontend/src/api/requestError.test.js` | 前端错误契约和防重复提示测试。 |
| `frontend/package.json` | 新增 `npm test` 脚本。 |
| `frontend/src/views/EquipmentDetail.vue` | 页面错误提示改为使用统一错误工具，避免重复提示。 |
| `frontend/src/views/PersonnelDetail.vue` | 页面错误提示改为使用统一错误工具，避免重复提示。 |
| `frontend/src/views/Orders.vue` | 订单操作错误统一处理，并忽略确认框取消事件。 |
| `frontend/src/views/admin/EquipmentManage.vue` | 上传错误统一处理。 |
| `frontend/src/views/admin/PersonnelManage.vue` | 保存/删除错误统一处理。 |

### 文档

| 文件 | 作用 |
| --- | --- |
| `docs/DEVELOPMENT_BASELINE.md` | 标注 Phase 1 修复状态和最新测试结果。 |
| `docs/PHASE_1_CHANGELOG.md` | 本阶段交付、文件作用、验证结果和剩余问题。 |

## 3. 验证命令与真实结果

### 后端

```powershell
cd backend
mvn -B test
```

真实结果：`Tests run: 34, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。

说明：本机 Codex 沙箱内 Javac 无法遍历工作区目录，测试在沙箱外执行；项目构建配置未保留临时兼容方案。

### 前端

```powershell
cd frontend
npm test
```

真实结果：5 个测试通过，0 失败。

```powershell
cd frontend
npm run build
```

真实结果：`✓ built in 809ms`，构建成功。

构建仍有既有大 chunk 告警：主包约 764.52 kB，图表包约 1,122.42 kB。

### 路由与鉴权验证覆盖

自动化测试覆盖以下请求：

| 请求 | 预期结果 |
| --- | --- |
| `GET /` | 回退到 `index.html`，HTTP 200 |
| `GET /index.html` | 直接返回前端入口，HTTP 200 |
| `GET /home` | 回退到 `index.html`，HTTP 200 |
| `GET /equipment` | 回退到 `index.html`，HTTP 200 |
| `GET /admin/orders` | 回退到 `index.html`，HTTP 200 |
| `GET /api/admin/dashboard`（未登录） | HTTP 401 JSON |
| `GET /api/not-exists`（已认证） | HTTP 404 JSON，不返回 index.html |

## 4. 未解决与后续建议

1. `P0-01`：仓库仍缺少完整基础建表 SQL，新环境无法仅靠仓库 SQL 从空库初始化。
2. `P0-03`：订单明细仍没有查询接口和前端详情入口，管理员审批仍缺少明细审计视图。
3. 订单并发锁顺序、过去时间预约、人员物理删除保护、收入口径和上传孤儿文件等 P1/P2 项未在本阶段处理。
4. 前端仍只有 Node 级工具测试，未引入 Vitest/Playwright 组件或端到端测试。
5. 本机 Maven 仓库目录存在写权限和锁文件告警；不影响本次测试通过，但后续 CI/依赖升级需要清理本地仓库权限。
