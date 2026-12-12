# Changelog

本项目的所有重要变更记录在此文件。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

各阶段的实施细节与验证记录见 [`docs/history/DEVELOPMENT_HISTORY.md`](docs/history/DEVELOPMENT_HISTORY.md)，
发布前的整理清单与实测数据见 [`docs/RELEASE_CHECKLIST.md`](docs/RELEASE_CHECKLIST.md)。

## [1.0.0] - 2026-12-12

首个公开版本：摄影器材租赁 + 摄影师 / 化妆师档期预约。

### Added

- **器材租赁**：分类浏览、关键词搜索、品牌与价格筛选、排序与分页；详情页按租赁时段展示未来 7 天可用量
- **在线预订**：按租赁时间创建订单，器材按时段占用总量校验多库存，摄影师 / 化妆师按独占档期校验
- **订单闭环**：待审核 → 已支付 → 租赁中 → 已完成 / 已取消 / 已逾期，含取消、归还、审批通过、拒绝
- **摄影师与化妆师**：公开列表与详情、档期查询、后台增删改查与软删除
- **维保记录**：分页筛选、新建、状态流转
- **管理后台**：数据看板、器材管理（含图片上传、上架 / 下架 / 维修、库存容量调整）、分类管理、订单管理、维保管理
- **数据图表**：近 7 天已完成订单收入、热门器材 Top 5、订单状态分布
- **图片体系**：响应式 WebP（480 / 960 / 1600）、器材白底衍生图、加载失败兜底
- **工程配套**：Flyway 版本化迁移（V1 / V2 / V3 + 可选演示数据）、GitHub Actions CI（后端单测 + MySQL 集成 + 前端单测 + Playwright E2E）

### Security

- 生产 profile 强制要求数据库凭据、JWT Secret、上传目录与 CORS 来源，缺失或不安全时拒绝启动（`ProductionConfigurationValidator`）
- JWT 无状态认证 + 角色鉴权，用户侧与管理侧接口分离；越权请求返回统一的 401 / 403 响应体
- 上传文件类型、尺寸与存储路径边界校验
- 移除遗留 Redis 依赖与配置
- 图片处理脚本移除硬编码数据库口令回退、绝对路径默认值与命令行明文口令传参

### Changed

- 前端统一样式体系：`tokens.css` 设计变量 + `admin.css` 后台样式
- 器材图片展示画布统一纯白，产品图取消降饱和与悬停缩放，保留原始外观
- 前端改为按需引入：Element Plus 组件与样式、ECharts 图表与交互组件均按需注册，
  业务入口 1,222 KB → 13.8 KB，`vendor-element-plus` 909 KB → 385 KB
- `uploads/white/` 48 张器材白底图重压：13.69 MB → 2.42 MB，像素尺寸与引用路径不变
- 移除未使用的 `vue-echarts` 依赖，改由 `echarts/core` 直接按需注册

### Fixed

- 订单实际规则与并发占用不一致：改为在稳定资源锁顺序下校验容量，避免超卖
- 器材库存容量下调与下单竞态：容量读取与写入同事务、器材行锁下执行
- SPA 前端路由刷新 404：新增 `SpaFallbackFilter`
- 订单详情缺少用户与快照信息：补齐 `OrderDetailResponse`

### Removed

- 未使用的 Redis 配置与依赖
- `uploads/personnel--*` 30 张与前端资源完全重复的人像图、`uploads/` 顶层 48 张不参与展示的器材原图
- 一次性视觉审计脚本迁出应用目录至 `tools/visual-audit/`
