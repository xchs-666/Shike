# 食刻 Iteration 0 实施记录

| 项目 | 内容 |
|---|---|
| 日期 | 2026-12-22 |
| 分支 | `feature/iteration-0` |
| 范围 | 工程骨架 + 登录 + 记录列表 + mock 适配 + 本地联调 |
| 后端端口 | `8081`（`8080` 已被本机另一个 Tomcat 占用） |
| 前端端口 | `5173` |

> Iteration 0 的目标是“能联调、能验证、能继续迭代”，不是完整产品。导入照片识别、手动记录 CRUD、分析、AI 咨询仍按计划在后续迭代实现。

## 1. 已完成

### 后端

- Java 21 + Spring Boot 3.5.16 + Maven Wrapper 3.9.16。
- MyBatis-Plus 3.5.19 + MySQL 8.0.46 + Flyway。
- Redis 8.12.2：JWT 退出黑名单。
- Spring Security + JJWT 0.12.6：JWT 登录、注册、退出、当前用户。
- 统一响应 `{ code, message, data, traceId }`；统一异常处理；traceId 过滤。
- 接口：
  - `POST /api/auth/register`
  - `POST /api/auth/login`
  - `POST /api/auth/logout`
  - `GET /api/auth/me`
  - `GET /api/records`
  - `GET /api/health`
- `GET /api/records` 支持 `date`、`page`、`size`；默认日期按 `Asia/Shanghai`。
- Flyway `V1__init_schema.sql` 创建 7 张业务表。
- `dev` profile 下的 mock 适配器：
  - `DishRecognitionClient`（返回固定候选）；
  - `LlmClient`（返回固定 mock 文本）。
- `dev` profile 演示数据：`demo / ShikeDemo#2026`，以及 1 条口水鸡记录。
- Springdoc OpenAPI：`/v3/api-docs`、`/swagger-ui/index.html`。

### 前端

- uni-app（Vue 3 + Vite + TypeScript）+ Pinia。
- 页面：登录/注册、首页、记录列表、分析占位、我的。
- 登录注册接入真实后端；Token 持久化；401 自动回到登录页。
- 首页展示今日记录数、总热量、最近记录。
- 记录页支持日期切换、列表展示、空状态、错误重试。
- 绿白主题，移动端优先；桌面浏览器内容列居中。
- 前端接口地址：`.env.development` 中的 `VITE_API_BASE_URL=http://127.0.0.1:8081`。
- 底部 tabBar 当前为文字版，无图标；后续可补图标。

### 质量

- 后端单元测试 23 个：JWT 生成/解析、错误 Token、登录错误密码、重复用户名、并发注册唯一键冲突、Redis 黑名单读取/写入失败降级、404/403 异常映射、个人资料读取/保存/完整度判断、BMR/TDEE 与推荐目标计算。
- `mvn test` 通过。
- `npm run type-check` 通过。
- `npm run build:h5` 通过。
- 使用 Playwright + 本机 Chrome 完成真实浏览器联调：
  - 登录页加载；
  - 使用演示账号登录；
  - 首页显示 320 kcal / 1 条记录；
  - 记录页显示口水鸡 200g / 320 kcal；
  - 我的页面显示演示账号。

## 2. 截图

### 登录页

![登录页](screenshots/login.png)

### 首页

![首页](screenshots/home.png)

### 记录列表

![记录列表](screenshots/records.png)

### 我的

![我的](screenshots/profile.png)

## 3. 如何运行

> Iteration 0 完成后，启动方式已改为仓库根目录脚本。脚本会根据当前仓库位置自动准备依赖，不需要修改任何绝对路径。详见 [本地开发环境](../本地开发环境.md)。

### 3.1 一键启动

```powershell
.\start-dev.cmd
```

脚本启动 MySQL 8（`127.0.0.1:3307`，库 `shike`）和 Redis（`127.0.0.1:6379`），后端（`http://127.0.0.1:8081`），前端（`http://127.0.0.1:5173`），并打开浏览器。

演示账号：`demo` / `ShikeDemo#2026`。

停止：`.\stop-dev.cmd`。

### 3.2 手动启动后端

```powershell
. .\scripts\env.ps1
cd apps\server
.\mvnw.cmd spring-boot:run
```

或先打包：

```powershell
.\mvnw.cmd -DskipTests package
java -jar target\shike-server-0.1.0-SNAPSHOT.jar
```

后端地址：`http://127.0.0.1:8081`。

Swagger：`http://127.0.0.1:8081/swagger-ui/index.html`。

### 3.3 手动启动前端

```powershell
. .\scripts\env.ps1
cd apps\web
npm.cmd ci
npm.cmd run dev:h5
```

前端地址：`http://127.0.0.1:5173`。

### 3.4 测试

```powershell
. .\scripts\env.ps1

cd apps\server
.\mvnw.cmd test

cd ..\web
npm.cmd run type-check
npm.cmd run build:h5
```

## 4. 当前限制

- 识别/LLM 只有 mock bean，尚未暴露接口，也未接真实百度/DeepSeek。
- 记录仅支持列表，尚未实现新增、修改、删除。
- 食物库搜索、自定义食物、手动记录属于 Iteration 1。
- 每日分析、周报、AI 咨询属于 v0.5。
- 管理后台、多轮 AI、小程序/App 不在本轮范围。
- 宏量营养素仍无数据源，页面按“暂无宏量营养数据”处理。
- 前端 tabBar 暂无图标。

## 5. 下一步：Iteration 1

1. 食物库搜索 + 自定义食物；
2. 手动新增/修改/删除记录；
3. 后端重算与幂等；
4. 百度识别适配 + 缓存 + 降级；
5. 识别候选确认并写入记录；
6. 记录页增加手动添加入口。

数据验收组可并行确认宏量营养素数据源，避免阻塞 v0.5。

## 6. 审查后修复（2026-12-22）

在 Iteration 0 联调后做了一轮代码审查，并修复了以下问题：

- 前端 401 时同步清空 Pinia 会话状态，修复 token 过期后登录页与首页互相跳转的死循环；
- Redis 黑名单读写失败时降级并记录日志，不再让所有鉴权请求返回 500；
- 并发注册触发唯一索引冲突时统一返回 409；
- MySQL 会话时区固定为 UTC，避免 `CURRENT_TIMESTAMP` 默认值与应用 UTC 时间不一致；
- 首页与记录页按日拉取全部分页，修复超过 20 条记录时热量合计偏小；
- 未匹配资源返回 404、权限不足返回 403，JWT Filter 关闭 Servlet 容器重复注册；
- 生产构建默认使用同源 API 地址，开发环境仍默认 `http://127.0.0.1:8081`。

验证：后端 `mvn test` 23 个单测通过；前端 `npm run type-check`、`npm run build:h5` 通过。
