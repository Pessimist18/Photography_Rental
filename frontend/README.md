# 前端

Vue 3 + Vite + Element Plus 管理界面。

## 开发

```powershell
npm ci
npm run dev
```

- 开发地址：`http://localhost:5173`
- `/api` 和 `/uploads` 默认代理到 `http://localhost:8080`

## 资源预约页面

- 摄影师列表：`/photographers`
- 摄影师详情与预约：`/photographers/:id`
- 化妆师列表：`/makeup-artists`
- 化妆师详情与预约：`/makeup-artists/:id`
- 摄影师后台管理：`/admin/photographers`
- 化妆师后台管理：`/admin/makeup-artists`

所有预约下单统一传 `resourceType`、`resourceId` 和 `quantity`；人员服务数量固定为 `1`。

## 构建

```powershell
npm run build
```

构建产物输出到 `dist/`，可由后端 `WebConfig` 直接托管。
