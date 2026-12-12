## 变更说明

<!-- 一句话说明这个 PR 做了什么、为什么需要 -->

## 关联 Issue

<!-- Closes #123 -->

## 类型

- [ ] 新功能（feat）
- [ ] 缺陷修复（fix）
- [ ] 重构 / 性能（refactor / perf）
- [ ] 文档 / 工程配置（docs / chore）
- [ ] 安全相关（security）

## 影响范围

- [ ] 后端接口 / 数据库迁移
- [ ] 前端页面 / 组件
- [ ] 构建、依赖或 CI
- [ ] 仅文档

## 自测情况

<!-- 粘贴实际执行的命令与结果，不要只写“已测试” -->

```bash
cd backend && mvn -B clean test     # 结果：
cd frontend && npm test             # 结果：
cd frontend && npm run build        # 结果：
```

## 检查项

- [ ] 未提交 `.env`、密钥或本机绝对路径
- [ ] 涉及数据库变更时新增了 Flyway 迁移（`V{n}__*.sql`），未修改历史迁移
- [ ] 涉及接口变更时已同步更新 README 的接口概览
- [ ] 新增/修改的业务规则有对应测试
