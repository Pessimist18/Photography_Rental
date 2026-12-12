# 发布核查清单（v1.0.0）

> 适用范围：`v1.0.0` ｜ 最后更新：2026-12-12
>
> 本文记录 1.0.0 对外发布前做过的整理与实测验证，以及明确留到后续版本再做的事项。
> 原则：只写实际跑过、能复现的结论；没验证的一律标注为未验证。

## 一、发布前整理

| 领域 | 变更 |
| --- | --- |
| 目录结构 | 根目录 10 份发布过程报告归档至 `docs/history/release/`，根目录只留配置、`CHANGELOG.md`、`LICENSE`、`README.md` |
| 文档收敛 | 30 份阶段报告（712 KB）收敛为 `docs/history/DEVELOPMENT_HISTORY.md` 一份时间线与决策记录，保留 1 份图片背景根因分析 |
| 脚本归位 | 一次性视觉审计脚本由 `frontend/scripts/` 迁到 `tools/visual-audit/`，与应用源码分离 |
| 仓库规范 | 新增 `.gitattributes`（统一 LF、二进制不转换）、`.env.example`（全量环境变量）、`.github/` 下的 PR 与 Issue 模板 |
| 许可证 | `LICENSE` 恢复为标准 MIT 全文（此前尾部附加说明会让平台把许可识别为 NOASSERTION） |
| 凭据 | `application-dev.yml` 的数据库口令不再有默认值；`ConfigurationProfileTest` 断言"无默认口令"防回归 |
| 静态资源 | `uploads/white/` 48 张器材白底图重压：13.69 MB → 2.42 MB，像素尺寸保持不变 |
| 打包 | ECharts 与 Element Plus 均改为按需引入，业务入口与第三方 chunk 分离 |
| CI | Phase 2–5 四段复制粘贴改为 `run_phase()` 循环，192 行 → 170 行 |

## 二、实测验证

```bash
# 后端（不设 DB_PASSWORD，模拟干净 clone）
cd backend && env -u DB_PASSWORD mvn -B clean test
# → 116 用例 / 0 失败 / 0 错误 / 29 跳过
#   跳过项均为无数据库环境下按设计跳过的集成用例，由 CI 的隔离 MySQL job 覆盖

# 前端
cd frontend && npm test        # → 8/8 通过
cd frontend && npm run build   # → 成功，dist 8.0 MB
```

`docs/screenshots/` 的 8 张界面图由 `tools/capture-readme-screenshots.mjs` 生成，
使用本地签发的只读 token 访问接口，不写数据库，可重复执行。

## 三、构建体积

| chunk | 优化前 | 优化后 | gzip |
| --- | --- | --- | --- |
| 业务入口 `index` | 1,222 KB | 13.8 KB | 4.9 KB |
| 图表 `vendor-echarts` | 1,121 KB | 551 KB | 187 KB |
| UI 库 `vendor-element-plus` | 909 KB | 385 KB | 118 KB |
| 全部 CSS | — | 300 KB | — |

体积下降来自两处：`Charts.vue` 只注册实际使用的图表与交互组件；
`vite.config.js` 用 `unplugin-vue-components` + `unplugin-element-plus` 按组件按需引入 Element Plus，
不再全量注册组件与全量引入样式。模板中的 `v-loading` 由解析器的 `directives` 选项按需注入。

图片重压后：白底图 48 张合计 2.42 MB，最长边仍为 1600 / 960 / 480 三档，
文件名与引用路径不变；抽样比对 1600 档与原图的 PSNR 约 44.8 dB。

## 四、CI

`.github/workflows/ci.yml` 在推送与 PR 时执行三个 job，均已在远端真实运行并通过：

1. 后端单元测试 `mvn -B clean test`
2. MySQL 8.0 隔离库集成测试（四个独立 schema，各自迁移两遍后跑集成用例）
3. 前端单元测试、构建、Playwright E2E（21 条链路，`/api` 由固定假数据拦截）

## 五、未验证项

| 项 | 说明 |
| --- | --- |
| `prod` profile 启动 | 需要独立生产库与绝对上传目录，本地未构造 |
| 视觉回归 | 仅对 8 张截图做目视复核，未做像素级 diff |
| 真实支付 | 未接入支付网关，`PAID` 由管理员审批触发 |

## 六、后续版本待办

1. **样式归并**：组件内 scoped 样式 3,157 行，重复的卡片、空状态、栅格可抽到共享样式，预计减 600–900 行。每页改动需与 `docs/screenshots/` 基线逐张比对。
2. **上传服务合并**：`FileUploadService` 与 `FileStorageService` 职责重叠，合并后需重跑两个现有测试类。
3. **路由级懒加载**：`vendor-echarts`（551 KB）与 `vendor-element-plus`（385 KB）仍在首屏链路，可按路由拆分。
4. **后台订单表列宽**：1440 宽下"结束时间"列被截断，属于列宽设定问题。
5. **图片托管策略**：`uploads/` 随历史累积会持续增大仓库体积，长期可迁对象存储，仓库只留 `docs/screenshots/`。
6. **`frontend/README.md` 与根 README 内容重叠**，可合并或改为指向根 README 的短说明。
