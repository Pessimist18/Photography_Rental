# 发布检查清单

> 生成时间：2026-12-12
> 基线：`main` @ `cdf34fc`（本清单提交前）
> 说明：本清单区分「已处理」「待你决策」「v1.1 待办」三类，避免把未做的事写成已完成。

## 一、已处理（本次四个提交）

| 领域 | 变更 | 提交 |
| --- | --- | --- |
| 目录整洁 | 根目录 10 份 `GITHUB_*.md` 归档至 `docs/history/release/`；根目录只剩 `.gitignore` / `.env.example` / `.gitattributes` / `CHANGELOG.md` / `LICENSE` / `README.md` + 目录 | `4dfe750` |
| 文档合并 | Phase 6.4 四轮迭代报告（C/D/E-根因/E-整改）合并为 `docs/history/PHASE_6_4_IMAGE_BACKGROUND.md`，26 文件变更、-212 行 | `4dfe750` |
| 脚本归位 | `frontend/scripts/` 8 个一次性视觉审计脚本迁至 `tools/visual-audit/`，与应用源码分离 | `4dfe750` |
| 文档纠错 | `IMAGE_MANIFEST.md` 移除 10 条指向不存在的 `defaults/`、`personnel--default--*` 的失效槽位；兜底规则按实际实现（运行时复用真实器材/人员图）重写；修复 `process-editorial-images.py` 死链 | `4dfe750` |
| 换行符 | 新增 `.gitattributes`：统一 LF、二进制不转换、`.sh/.mjs` 锁 LF、`.bat/.cmd` 锁 CRLF | `1097611` |
| 环境模板 | 新增 `.env.example`（数据库/JWT/上传/CORS/Flyway/profile 全量变量） | `1097611` |
| 变更日志 | 新增根目录 `CHANGELOG.md`（Keep a Changelog，`1.0.0` 段）；四份分阶段日志移入 `docs/history/` 并修正内链 | `1097611` |
| 协作模板 | 新增 `.github/PULL_REQUEST_TEMPLATE.md`、`.github/ISSUE_TEMPLATE/bug_report.md` | `1097611` |
| README 可视化 | 新增 `docs/screenshots/` 8 张界面截图（1600×1000，WebP 24–70KB），README 顶部加 CI/Java/Vue/License 徽章与「界面预览」四行双列 | `1097611` / `cdf34fc` |
| 截图可复现 | 新增 `tools/capture-readme-screenshots.mjs`：Chrome + 已知 dev 密钥签只读 token，不写库；`docs/screenshots/CAPTURE_REPORT.md` 记录每张的 API 失败情况（全部为「无」） | `cdf34fc` |
| README 纠错 | 移除已删除的 Redis 技术栈条目与 4 个 `REDIS_*` 环境变量；Flyway 示例口令改为占位符 | `1097611` / `9378d22` |
| 凭据清理 | `application-dev.yml` 的 `DB_PASSWORD` 改为无默认值；README 新增「配置环境变量」步骤；`ConfigurationProfileTest` 改为断言「无默认口令」防回归 | `9378d22` |
| 打包优化 | `Charts.vue` 改 echarts 按需引入：Charts chunk 1,121KB → 551KB（gzip 373 → 187KB）；`vite.config.js` 加 `manualChunks`，业务入口 `index` 1,221KB → 13.8KB | `290d5fb` |
| CI 精简 | Phase 2–5 四段复制粘贴改为 `run_phase()` 循环，192 → 170 行；YAML 解析与 `bash -n` 通过 | `1ccde8d` |

## 二、验证结果（实测，可复现）

```bash
# 后端（特意不设 DB_PASSWORD，模拟干净 clone）
cd backend && env -u DB_PASSWORD mvn -B clean test
# -> 116 用例 / 0 失败 / 0 错误 / 29 跳过

# 前端
cd frontend && npm test          # -> 8/8 通过
cd frontend && npm run build     # -> 成功 1.66s；dist 8.7MB
```

构建体积变化：

| chunk | 改造前 | 改造后 | gzip 变化 |
| --- | --- | --- | --- |
| `Charts` / `vendor-echarts` | 1,121 KB | 551 KB | 373 KB → 187 KB |
| `index`（业务入口） | 1,222 KB | 13.8 KB | 389 KB → 4.9 KB |
| `vendor-element-plus` | — | 909 KB | 274 KB |

## 三、待你决策

1. **推送方式（唯一不可逆的一步）**
   远端 `origin/main` 是 7 条旧提交，本地是 16+5 条重写历史，两者无共同祖先。
   推 B 线需要 `git push --force origin main`，会覆盖远端现有历史。
   详细执行单见仓库外的 `PUBLISH_PUSH_PLAN.md`（含兜底与验证步骤）。
   推送前请自行确认远端是否还有你不想丢的分支/tag —— 本次环境无法访问 GitHub（`ls-remote` 502）。

2. **`uploads/white/` 的 48 张图（14MB）是否长期留在 Git**
   当前在仓库历史里（`.git` 22MB）。可接受，但以后每次换图都会永久累积。
   可选方案：迁对象存储/CDN，仓库只保留 `docs/screenshots/`。
   本次未改动，避免影响 `clone` 即可运行的可复现性。

3. **`vue-echarts` 依赖已装但全项目零引用**
   删除需要 `npm uninstall vue-echarts` 改 `package-lock.json`，本次环境无法联网安装，
   故未动。见下方 v1.1 第 1 项。

## 四、v1.1 待办（有明确做法，本次因风险或环境未做）

1. **清理无用依赖**：`frontend/package.json` 的 `vue-echarts`（`grep` 全仓 0 引用）。
   `npm uninstall vue-echarts` 后 `npm run build` 复验。

2. **element-plus 按需导入**：当前 `vendor-element-plus` 仍 909KB，是唯一残留的 >500KB 警告。
   做法：加 `unplugin-vue-components` + `unplugin-auto-import` + `ElementPlusResolver`，
   移除 `main.js` 里 `import 'element-plus/dist/index.css'` 与全量注册。预计降到 ~300KB。
   需联网安装 devDependencies，故本次未做。

3. **样式归并**：Vue 组件内 scoped 样式 3157 行 vs 共享样式 523 行；
   最大四处 `Equipment.vue` 483 / `Home.vue` 479 / `Layout.vue` 349 / `Login.vue` 250。
   把重复的卡片、空状态、栅格、遮罩抽到 `src/styles/components.css`，预计砍 600–900 行。
   ⚠️ 每改一页都要截图对比，必须与 `docs/screenshots/` 基线逐张复核，避免视觉回退。

4. **后端服务合并**：`FileUploadService`(61 行) 与 `FileStorageService`(138 行) 职责重叠，
   合并为一个入口。涉及上传补偿删除与路径边界校验，需配套跑 `FileStorageServiceTest` 与
   `FileUploadControllerTest`。

5. **后台订单表列宽**：`/admin/orders` 在 1440 宽下「结束时间」被截断（已用 1600 宽规避截图）。
   属于 `OrderManage.vue` 的列宽设定问题，建议给时间列更宽或换行显示。

6. **`docs/history/` 继续精简**：现存 15 份约 380KB，建议只留 4–5 份
   （`PHASE_6_3_1_REAL_API_TEST_PLAN.md` 71KB、`PHASE_6_FRONTEND_AUDIT.md` 46KB 属过程性长文）。

7. **`frontend/README.md` 与根 README 内容重叠**，可合并或改为指向根 README 的短说明。

## 五、未验证项（如实声明）

| 项 | 原因 |
| --- | --- |
| GitHub Actions 实际运行 | 本机无法访问 GitHub；CI 仅做 YAML 解析与 `bash -n` 语法校验，数据库集成 job 的真实行为需首次 push 后确认 |
| Playwright E2E（21 条） | 本机未安装 Playwright 浏览器且无法联网下载；截图改用系统 Chrome（`channel: 'chrome'`）完成 |
| `prod` profile 启动 | 需要独立生产数据库与绝对上传目录，本次未构造 |
| 视觉回归 | 未做像素级 diff；仅对 8 张截图做目视复核 |
