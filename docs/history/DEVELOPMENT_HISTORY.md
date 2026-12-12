# 开发历程

> 本文取代原先 30 余份阶段过程报告（Phase 1–6.4、GITHUB_PHASE_D0–D7）。
> 详细报告已从公开目录移除，需要原文时可按文末命令从 Git 历史取回。

## 时间线

| 时间 | 阶段 | 主要交付 |
|---|---|---|
| 2026-08-27 | 项目初始化 | Spring Boot + Vue 3 前后端分离骨架；器材、分类、订单基础 CRUD |
| 2026-08-28 – 08-31 | 文件上传与维保记录 | 图片上传接口、维保记录模块、管理端维保页面、器材图片关联、图表深色主题 |
| 2026-12-08 | 器材租赁与档期预约 | 摄影师 / 化妆师档期建模、器材时段容量预约、订单状态流转、并发控制 |
| 2026-12-11 | 发布前清洗（D0–D8） | 重复人像与器材原图去重、历史 JWT 材料脱敏、脚本归位、CI 建设 |
| 2026-12-12 | 发布收尾 | `.gitattributes` / `.env.example` / `CHANGELOG` / README 截图；安全与性能修复；`v1.0.0` |

## 关键技术决策

**1. 迁移链固定为 `V1 -> V2 -> V3`，共 11 张业务表。**
`category`、`equipment`、`equipment_image`、`maintenance_record`、`makeup_artist`、`order`、
`order_item`、`photographer`、`schedule`、`sys_config`、`user`。
`db/seed`、`db/demo`、`db/checks` 刻意不进入默认迁移路径——演示与校验数据可以存在，但不会随生产启动
自动落库。

**2. 两种库存模型并存，是刻意设计而非不一致。**
器材按**时段容量**计：`equipment.available_stock` 不随下单递减，冲突靠订单时间区间判定，
因此同一件器材可在不重叠时段被多人预约。摄影师与化妆师按**独占档期**计：`schedule` 表保证
同一时间段只能有一单。两种语义混用会直接导致超卖或档期撞车，因此规则集中在
`OrderStatusRules` 与 `ScheduleService`，不散落在 Controller。

**3. 下单一致性依赖数据库锁 + 事务，不做应用层乐观重试。**
下单路径在事务内对目标资源行加锁，订单状态机单点收敛；预约时间校验前置到入参校验阶段，
失败快速返回而不是走到写入再回滚。

**4. 图片兜底不设独立默认图文件。**
接口无图时按品类关键词复用一张真实器材图，人员图同理。原因：独立默认图会与真实内容产生
风格断裂，且需要额外维护一套素材。兜底逻辑在 `frontend/src/assets/images/index.js`。

**5. 前端按需引入 + 手动拆包。**
`echarts` 由全量 `import * as echarts` 改为 `echarts/core` + 仅注册实际使用的三类图表；
`vite.config.js` 用 `manualChunks` 把 element-plus / echarts / vue / axios 拆为独立 chunk。
结果：Charts chunk 1,121 KB → 551 KB（gzip 373 → 187 KB），业务入口 1,222 KB → 13.8 KB。

**6. 器材白底问题不是 CSS 问题。**
Phase 6.4 第一轮把暖色归因于容器背景，改完 `#FFFFFF` 后依旧存在；第二轮用真实浏览器取计算
样式，确认容器背景本就是 `rgb(255,255,255)`，暖色来自图片像素（多数 `rgb(247,246,242)`）。
根因是图片处理管线把透明区域压成 `#F7F5F0`，48 个变体全部受影响。最终方案是替换白底衍生版本
并锁定处理脚本，详见 [`PHASE_6_4_IMAGE_BACKGROUND.md`](PHASE_6_4_IMAGE_BACKGROUND.md)。

## 验证方式

| 层级 | 手段 | `v1.0.0` 时结果 |
|---|---|---|
| 后端单元 | JUnit 5 + Mockito | 116 用例 / 0 失败 / 29 跳过（跳过为需真实 MySQL 的集成测试） |
| 前端单元 | Node 内置测试 | 8 / 8 |
| 端到端 | Playwright（Mock API，不连后端） | 21 条（10 + 11） |
| CI | GitHub Actions：Linux + MySQL 8.0，走完整迁移链后跑测试 | 1 次运行，green |
| 界面 | 本地 MySQL 真实数据 + 管理端只读 token 截图 | 8 张，无接口失败 |

后端集成测试要求测试库名带阶段前缀（如 `photography_rental_phase2_test_`），
测试类会主动拒绝其它库名，防止误连业务库——这条约束在 CI 与本地都生效。

## 阶段报告去哪了

`v1.0.0` 发布后，30 余份过程报告从公开目录移除：它们体量大（712 KB）、大量篇幅是当时的
执行边界声明与过程记录，结论已被 README 与 CHANGELOG 覆盖。原文仍在 Git 历史中，可直接取回：

```bash
# 列出发布时完整的报告清单
git ls-tree -r --name-only 4eab285 docs/history

# 取出某一份原文
git show 4eab285:docs/history/PHASE_3_CHANGELOG.md
```

公开目录保留了一份技术文档：

- [`PHASE_6_4_IMAGE_BACKGROUND.md`](PHASE_6_4_IMAGE_BACKGROUND.md)——器材白底问题的完整根因分析：
  一次误判（把暖色归因于容器背景）、像素级定位、处理管线根因与验收结果。
