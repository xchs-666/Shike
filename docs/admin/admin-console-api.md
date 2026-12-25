# 食刻管理后台 API 契约（v0.2 草案）

> 供后端与管理端前端并行开发使用。所有接口沿用现有统一响应：
> `{ "code": "OK", "message": "success", "data": ..., "traceId": "..." }`。
> 错误时 `code` 为错误码（如 `VALIDATION_ERROR`、`NOT_FOUND`、`FORBIDDEN`），HTTP 状态与错误码对应。

## 0. 认证与角色

- 管理接口统一前缀 `/api/admin/**`，需要 `ROLE_ADMIN`。
- 管理员登录复用 `POST /api/auth/login`；账号 `admin / ShikeAdmin#2026`（本地 dev）。
- 用户表新增 `role` 字段：`USER` / `ADMIN`，JWT 中带 `role` 声明。
- 在线状态：每个携带 JWT 的请求都会刷新 Redis `presence:user:<id>`（TTL 5 分钟）。管理端轮询 `/api/admin/users/online` 获取在线用户。

## 1. 用户管理

### 用户分页 `GET /api/admin/users`

Query：`page`（默认 1）、`size`（默认 20，最大 100）、`keyword`、`status`（1/0）、`role`（USER/ADMIN）。

Data：分页结构

```json
{
  "items": [
    {
      "id": 1,
      "username": "demo",
      "nickname": "演示用户",
      "avatarUrl": null,
      "role": "USER",
      "status": 1,
      "gender": 1,
      "goalType": 2,
      "birthDate": "2004-01-01",
      "recordCount": 12,
      "feedbackCount": 1,
      "online": true,
      "lastSeen": "2026-12-25T16:20:11+08:00",
      "lastLoginAt": "2026-12-25T10:00:00+08:00",
      "createdAt": "2026-12-01T09:00:00+08:00"
    }
  ],
  "total": 1,
  "page": 1,
  "size": 20
}
```

- `gender`：0 未知 / 1 男 / 2 女；`goalType`：1 减重 / 2 维持 / 3 增重。
- `online` 由在线心跳决定；`lastSeen` 只有在线时有值。

### 在线用户 `GET /api/admin/users/online`

```json
{
  "items": [
    { "userId": 1, "username": "demo", "nickname": "演示用户", "avatarUrl": null, "role": "USER", "lastSeen": "2026-12-25T16:20:11+08:00" }
  ],
  "total": 1
}
```

### 用户详情 `GET /api/admin/users/{id}`

包含用户基本字段、角色、状态、最近登录/活跃，以及资料（性别、出生日期、身高、体重、活动水平、目标类型）和统计（记录数、反馈数、咨询数）。

### 修改状态 `PUT /api/admin/users/{id}/status`

Body：`{ "status": 0 }`（1 正常 / 0 禁用）。Data 返回 `{ "id": 1, "status": 0 }`。

### 修改角色 `PUT /api/admin/users/{id}/role`

Body：`{ "role": "ADMIN" }`。不能禁用或降级自己。

### 重置密码 `PUT /api/admin/users/{id}/password`

Body：`{ "password": "NewPass#2026" }`（至少 8 位）。Data 返回 `{ "id": 1 }`。

## 2. 操作日志 `GET /api/admin/operation-logs`

Query：`page`、`size`、`module`、`action`、`operator`（用户名模糊）、`status`（SUCCESS/FAILED）、`from`、`to`（ISO 日期）。

```json
{
  "items": [
    {
      "id": 1,
      "operatorId": 2,
      "operatorName": "admin",
      "module": "用户管理",
      "action": "封禁用户",
      "method": "PUT",
      "path": "/api/admin/users/1/status",
      "ip": "127.0.0.1",
      "params": "{\"status\":0}",
      "status": "SUCCESS",
      "errorMessage": null,
      "costMs": 12,
      "createdAt": "2026-12-25T16:20:11+08:00"
    }
  ],
  "total": 1,
  "page": 1,
  "size": 20
}
```

敏感字段（password、apiKey、secretKey、token、authorization）在 `params` 中打码。

## 3. 用户统计与可视化

### 总览 `GET /api/admin/stats/overview`

```json
{
  "totalUsers": 128,
  "newToday": 3,
  "activeToday": 42,
  "onlineNow": 7,
  "totalRecords": 1024,
  "totalConsult": 96,
  "recognitionToday": 12,
  "consultToday": 5,
  "pendingFeedback": 2
}
```

### 趋势 `GET /api/admin/stats/trends?days=30`

```json
{
  "registration": [ { "date": "2026-12-01", "count": 4 } ],
  "activeUsers":  [ { "date": "2026-12-01", "count": 20 } ],
  "records":      [ { "date": "2026-12-01", "count": 33 } ],
  "recognition":  [ { "date": "2026-12-01", "count": 5 } ],
  "consult":      [ { "date": "2026-12-01", "count": 3 } ]
}
```

### 分类统计 `GET /api/admin/stats/segments`

```json
{
  "gender": [ { "name": "男", "value": 60 }, { "name": "女", "value": 50 }, { "name": "未知", "value": 18 } ],
  "age":    [ { "name": "18 岁以下", "value": 2 }, { "name": "18-22 岁", "value": 88 }, { "name": "23-30 岁", "value": 30 }, { "name": "30 岁以上", "value": 8 } ],
  "goal":   [ { "name": "减重", "value": 40 }, { "name": "维持", "value": 70 }, { "name": "增重", "value": 18 } ],
  "feedbackStatus": [ { "name": "待处理", "value": 2 }, { "name": "处理中", "value": 1 }, { "name": "已解决", "value": 5 }, { "name": "已关闭", "value": 0 } ]
}
```

## 4. 用户反馈

### 管理列表 `GET /api/admin/feedback`

Query：`page`、`size`、`status`（PENDING/PROCESSING/RESOLVED/CLOSED）、`category`、`keyword`。

Item：

```json
{
  "id": 1,
  "userId": 1,
  "username": "demo",
  "nickname": "演示用户",
  "category": "BUG",
  "content": "登录页在安卓机上错位",
  "contact": "13800000000",
  "images": ["https://example.com/a.jpg"],
  "status": "PENDING",
  "reply": null,
  "repliedByName": null,
  "createdAt": "2026-12-25T16:20:11+08:00",
  "repliedAt": null
}
```

### 详情 `GET /api/admin/feedback/{id}`

同上，可包含 `updatedAt`。

### 回复 `PUT /api/admin/feedback/{id}/reply`

Body：`{ "reply": "已记录，下个版本修复" }`。回复后状态自动变为 `RESOLVED`。

### 修改状态 `PUT /api/admin/feedback/{id}/status`

Body：`{ "status": "PROCESSING" }`。

### 用户端提交 `POST /api/feedback`（普通用户）

Body：`{ "category": "BUG", "content": "...", "contact": "可选", "images": ["可选数组"] }`。

### 用户端我的反馈 `GET /api/feedback/my?page&size`

## 5. 更新日志

### 管理列表 `GET /api/admin/changelogs`

Query：`page`、`size`、`published`（可空）。Item：

```json
{ "id": 1, "version": "v0.1.1", "title": "新增 AI 营养师", "content": "正文", "tags": "AI,对话", "published": 1, "createdAt": "..." }
```

### 新增 `POST /api/admin/changelogs`

Body：`{ "version": "v0.2.0", "title": "...", "content": "...", "tags": "可选", "published": 0 }`

### 修改 `PUT /api/admin/changelogs/{id}`

同新增字段（version 唯一）。

### 发布/下线 `PUT /api/admin/changelogs/{id}/publish`

Body：`{ "published": 1 }`。

### 删除 `DELETE /api/admin/changelogs/{id}`

### 客户端公开接口 `GET /api/changelog?published=true&page&size`

返回已发布列表（供 H5/小程序“关于/更新日志”页）。

## 6. 网络与系统配置

### 配置列表 `GET /api/admin/configs`

```json
{
  "items": [
    {
      "key": "llm.api-key",
      "category": "AI 服务",
      "description": "DeepSeek API Key",
      "isSecret": true,
      "value": null,
      "masked": "sk-****",
      "restartRequired": false,
      "updatedAt": "2026-12-25T16:20:11+08:00"
    },
    {
      "key": "consult.user-daily-limit",
      "category": "AI 服务",
      "description": "普通用户每日 AI 咨询次数",
      "isSecret": false,
      "value": "10",
      "masked": null,
      "restartRequired": false,
      "updatedAt": "..."
    }
  ],
  "categories": ["AI 服务", "图片识别", "微信小程序", "系统运行"]
}
```

### 修改配置 `PUT /api/admin/configs/{key}`

Body：`{ "value": "新值" }`。密钥类配置只接受写入，不回显明文。

- 默认配置键：
  - AI 服务：`llm.base-url`（默认 https://api.deepseek.com）、`llm.model`（deepseek-chat）、`llm.api-key`（密钥）、`llm.max-tokens`（默认 2000）、`consult.user-daily-limit`（默认 10）
  - 图片识别：`baidu.api-key`（密钥）、`baidu.secret-key`（密钥）
  - 微信小程序：`wechat.app-id`、`wechat.app-secret`（密钥）、`wechat.request-domain`（默认 https://example.com）
  - 系统运行：`cors.allowed-origins`（默认 http://localhost:*,http://127.0.0.1:*）、`upload.max-size-mb`（默认 5）

- 说明：
  - `llm.*`、`baidu.*`、`consult.user-daily-limit` 修改后即时生效；
  - `wechat.*` 供后续小程序开放使用；
  - `cors.*`、`upload.*` 需要重启后端生效（接口返回 `restartRequired=true`）。

## 7. AI 咨询角色限次

- 管理员调用 `POST /api/consult` 不计数、不限制。
- 普通用户按 `consult.user-daily-limit` 限制，每日成功调用计数。
- `POST /api/consult` 返回 `ConsultData`：`{ answer, date, remainingQuota, model }`；管理员 `remainingQuota = -1`。
- `GET /api/consult/quota` 返回 `{ date, limit, used, remaining, unlimited }`；管理员 `unlimited=true`。

## 8. 管理端前端（apps/admin）

- 独立 Vue3 + Vite + TypeScript + Element Plus + ECharts 单页应用，开发端口 5174，Vite 代理 `/api` 到 `http://127.0.0.1:8081`。
- 登录页复用 `/api/auth/login`；保存 JWT 到 localStorage；请求拦截器加 `Authorization`；401 跳登录。
- 侧边栏模块：仪表盘、用户管理、操作日志、统计分类、网络配置、用户反馈、更新日志。
- 用户管理页：表格 + 搜索 + 状态/角色操作 + 重置密码；顶部在线用户条/抽屉显示在线列表。
- 仪表盘：总览卡片 + ECharts 折线图/饼图（注册与活跃趋势、用户分类）。
- 反馈页：状态筛选、详情抽屉、回复/状态流转。
- 更新日志：表格 + 新增/编辑/发布/删除。
- 网络配置：按分类分组表单，密钥输入框带“修改密码”掩码语义，保存后提示是否重启。
