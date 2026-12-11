# GitHub 发布最终报告（Phase B/C 受控整改）

- 执行依据：GITHUB_RELEASE_AUDIT_REPORT.md + 用户 2026-12-11 整改授权
- 状态：**受控整改与验证全部完成，停在 Git 提交前**。未执行任何 commit / push / force push；未触碰数据库。
- 备份位置：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_backup_20261211/`
- 归档位置：`C:/Users/Q/Desktop/Thesis/Spring_Photography_Rental_archive_20261211/`

---

## 1. 优化前后对比

| 指标 | 优化前（Phase A 实测） | 优化后（实测） |
|---|---:|---:|
| 项目文件数（不含依赖/构建/.git） | 936 | 424 |
| 项目体积（同口径） | 133.8 MB | 27.6 MB（-79%） |
| 图片数量 / 体积 | 685 个 / 132.2 MB | 199 个 / 26.3 MB（全部有引用或为发布必需） |
| Java 文件 | 101 | 100（移除 RedisConfig.java） |
| Vue 文件 | 25 | 24（移除 SectionHeader.vue） |
| npm 直接依赖 | 12 | 12（安全升级：axios 1.22.0、vue 3.5.47、vite 8.4.2） |
| Maven 直接依赖 | 11 | 10（移除 spring-boot-starter-data-redis） |
| 后端测试 | 116 用例 0 失败（14 跳过） | 116 用例 0 失败（29 跳过，均为无 DB 环境按设计跳过） |
| 前端单测 / E2E | - | 8/8 通过；Playwright 21/21 通过 |
| Git 历史中的旧 JWT 密钥 | 10 个提交中 8 个含密钥 | **0 个提交含密钥**（清洗版仓库） |

## 2. 删除清单（均已先留档至 archive/deleted-copies）

| 文件 | 理由 | 验证 |
|---|---|---|
| frontend/src/components/SectionHeader.vue | 零引用组件 | rg 全源码零命中；构建无影响 |
| frontend/debug-*.png（4 个，630 KB） | 调试截图，零引用 | rg 零命中；授权删除 |
| frontend/src/assets/images/equipment/（78 WebP，2.6 MB） | 零引用，且与 uploads 顶层 100% 字节重复 | glob 不覆盖；构建成功 |
| frontend/src/assets/images/defaults/（10 WebP，1.1 MB） | 零引用（旧兜底方案） | 同上 |
| frontend/src/assets/images/personnel/personnel--default--*（19 WebP） | 零引用且不匹配 glob 模式 | 同上 |
| backend/.../config/RedisConfig.java + pom Redis 依赖 + application.yml redis 块 | 全项目无业务引用 | 全量后端测试通过 |

## 3. 修改清单

| 文件 | 修改 | 原因 |
|---|---|---|
| .gitignore | 1) uploads/white/ 白名单入库；2) 新增本地归档与调试产物忽略规则 | 发布资产入库（授权决策 2）；防止 QA 产物再次混入 |
| backend/pom.xml | 移除 spring-boot-starter-data-redis | F-06 未使用依赖 |
| backend/src/main/resources/application.yml | 移除 spring.data.redis 配置块 | 同上 |
| frontend/package.json + package-lock.json | npm audit fix 最小升级 | F-05：6 high → 0 漏洞（未用 --force） |
| README.md | 追加「许可证 / 安全注意事项」章节 | 发布材料；JWT 轮换说明与素材署名指引 |
| GITHUB_RELEASE_AUDIT_REPORT.md | 修正未提交文件计数 39 → 51 | 事实修正 |

新增文件：LICENSE（MIT，仅覆盖源代码）、docs/IMAGE_LICENSES.md（第三方素材署名，CC BY-SA 4.0 独立署名）。
移动整理：19 份根目录历史报告 + 1 份重复 SQL 副本 → docs/history/。

## 4. 保留清单（核心资产完好）

- 全部业务源码（含全部未跟踪成果，未被清洗与归档操作触碰）
- backend/src/main/resources/db/ 全部 SQL（V1/V2/V3 schema、seed、demo、checks；重复副本移至 docs/history，未删除）
- uploads/white/ 48 张运行时必需 WebP（白名单已生效，git add --dry-run 验证可入库）
- frontend/src/assets/images/{home,login,misc,personnel}、frontend/public/、frontend/IMAGE_MANIFEST.md
- 全部测试（backend 23 个测试类 + frontend 单测 + 2 个 Playwright spec）
- docs/（迁移指南、开发基线、changelog、history/、IMAGE_LICENSES.md）
- scripts/ 与 frontend/scripts/（图像工具链）

## 5. 测试结果（逐项）

| 项 | 结果 | 说明 |
|---|---|---|
| 后端 mvn -B clean test | **通过** | BUILD SUCCESS，116 用例：0 失败 / 0 错误 / 29 跳过；跳过全部为 5 个 DB 集成测试类（无 DB 环境变量时按设计跳过，CI 有真实 MySQL 覆盖） |
| 前端单元测试 npm test | **通过** | 8/8 |
| 前端构建 npm run build | **通过** | 1.0s；index/Charts chunk 偏大警告为 echarts 既有情况（已知限制已记录） |
| 前端 E2E npm run test:e2e | **通过** | 21/21（Mock API 浏览器测试；/uploads 代理报错为无后端环境预期噪音） |
| 数据库迁移与联调 | 未执行 | 遵守数据库保护规则；CI 定义了隔离 schema 验证 |
| 真实浏览器全站视觉回归 | 未执行 | 未改动任何页面设计；建议提交授权后人工走查 |

## 6. 安全检查

### 6.1 Git 历史清洗（已完成，未推送）

- **备份**：backup/repo-mirror.git（--mirror，含全部 4 个 ref、10 个提交：主链 7 + filter-branch 遗留 refs/original 链 3）。发现仓库此前执行过一次 filter-branch（refs/original 残留），本次清洗一并处理。
- **清洗**：在 --no-local 全新克隆上运行 git filter-repo --replace-text，规则为 32 字符基础密钥串 → [REMOVED-JWT-SECRET]（覆盖 application.yml 双写形式与历史 README 截断示例）。
- **验证结果**：
  - 全部 7 个提交、全部文件：旧密钥扫描 **0 命中**（清洗前为 8 个提交、两类文件）；
  - 提交数量与消息序列与原主链完全一致（7=7，无剪除）；
  - **HEAD 树 blob 级完全一致**（git ls-tree -r 对比零差异）——清洗只改写历史，未改动任何当前内容；
  - HEAD application.yml 为 ${JWT_SECRET} 注入；
  - 清洗仓库无 remote（防误推）、工作树干净。
- **产物**：backup/cleaned-repo-fresh2/（可推送的干净历史）；镜像原件完整保留，可回退。
- **未推送**：遵守授权，等待单独指示。

### 6.2 敏感信息扫描（清洗版历史 + 当前工作区）

- 常见密钥模式（私钥 / AWS / GitHub Token / OpenAI / Slack / Google API Key）：**0 命中**。
- 工作区配置：全部环境变量注入；dev 默认值明确标注本地专用；生产 validator 拒绝开发值。
- npm 依赖漏洞：6 high → **0**。

## 7. 剩余问题（不隐瞒）

| 编号 | 问题 | 状态 |
|---|---|---|
| R-1 | 工作仓库本地历史仍含旧密钥；干净历史在 backup/cleaned-repo-fresh2 | 等待推送授权时按第 9 节流程切换 |
| R-2 | uploads 顶层 78 个 WebP 未入库（与前端打包资源完全重复；疑为本地 DB equipment.images 引用） | 仓库内无种子数据引用它们，全新克隆不受影响；是否入库待您决策 |
| R-3 | db/migration/ 目录已清空移除；Flyway 插件只指向 db/schema，行为不变 | 原件已保留在 docs/history |
| R-4 | 真实数据库集成测试与全站视觉回归未执行 | 需要 MySQL 环境授权后补充 |
| R-5 | index/Charts chunk 偏大（echarts） | 既有已知限制，非本次引入 |

## 8. Git 文件分组清单（提交计划，仅计划、未暂存）

按归属划分，每组一条 commit；**逐组显式 git add &lt;路径&gt;，禁止 git add .**：

**G1 基础结构与配置**：.gitignore、.github/workflows/ci.yml、backend/pom.xml、backend/.gitignore、backend/src/main/resources/application.yml、application-dev.yml、application-prod.yml、LICENSE

**G2 后端代码**：backend/src/main/java/（51 个修改 + 31 个新增 Java 文件；含 RedisConfig.java 删除）

**G3 前端代码**：frontend/index.html、frontend/package.json、frontend/package-lock.json、frontend/vite.config.js、frontend/src/（全部修改与新增）、frontend/playwright.config.js

**G4 数据库**：backend/src/main/resources/db/（schema / seed / demo / checks）

**G5 测试**：backend/src/test/（新增测试）、frontend/e2e/、frontend/src 内 *.test.js

**G6 文档**：README.md、docs/（含 history/ 与 IMAGE_LICENSES.md）、frontend/README.md、frontend/IMAGE_MANIFEST.md、GITHUB_RELEASE_AUDIT_REPORT.md、GITHUB_RELEASE_FINAL_REPORT.md

**G7 静态资产**：uploads/white/（48 WebP）、uploads/.gitkeep、frontend/src/assets/images/、frontend/public/（og / brand / favicon）

每组提交后建议复跑对应测试（后端组跑 Maven，前端组跑 npm 三件套）。

## 9. 推送授权后的历史切换流程（重要）

工作仓库本地历史仍含旧密钥（R-1）。获得推送授权后推荐流程：

1. 在 backup/cleaned-repo-fresh2 中按第 8 节分组完成全部提交（该仓库 HEAD 树与当前工作区已验证一致）；
2. git remote add origin https://github.com/Pessimist18/Photography_Rental.git；
3. 以 git push --force origin main 覆盖远程旧历史（仅凭您的明确授权执行）；
4. 所有环境部署全新随机 JWT_SECRET（例如 openssl rand -base64 48 生成），旧密钥永久作废；
5. 工作仓库建议删除后重新克隆，或将其 main 对齐新历史（届时工作树应已全部提交，无覆盖风险）。

## 10. 全新克隆运行条件

按第 8 节完成提交后，全新克隆即可运行：

1. MySQL 8：建库后按 docs/DATABASE_MIGRATION_GUIDE.md 执行 mvn -B flyway:migrate；
2. 后端：dev profile 直接启动（默认连接 localhost:3306/photography_rental）；prod profile 需注入 DB_URL、DB_USERNAME、DB_PASSWORD、JWT_SECRET、UPLOAD_DIR；
3. 前端：npm ci && npm run dev（/api、/uploads 代理到 8080）；
4. 图片：uploads/white/ 已随仓库分发，器材兜底图正常；人员兜底为打包资源；本地演示数据之外无图片依赖。

**未验证声明**：第 1-4 条依赖 G1-G7 全部入库后方可实测；当前所有成果尚未提交，因此「全新克隆可运行」是**基于资产完备性的推定结论**，不是已执行的验证。

---

**最终状态：Phase B 整改、测试、发布材料全部完成。工作区所有成果保留未提交，等待您审核后逐组授权提交与推送。**
