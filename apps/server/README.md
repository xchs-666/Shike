# 食刻后端（Spring Boot）

## 技术栈

- Java 21
- Spring Boot 3.5.16
- MyBatis-Plus 3.5.19
- MySQL 8.0.46（本地端口 3307）
- Redis 8.12.2（本地端口 6379）
- JWT（JJWT 0.12.6）
- Flyway 11.x
- springdoc OpenAPI

## 本地依赖与运行

推荐使用仓库根目录的一键脚本（自动准备 MySQL / Redis / JDK / Node，并启动后端）：

```powershell
.\start-dev.cmd
```

如果 MySQL / Redis 已经由启动脚本运行，也可以在本目录手动启动后端：

```powershell
. ..\..\scripts\env.ps1
.\mvnw.cmd spring-boot:run
```

后端：`http://127.0.0.1:8081`

更多说明见仓库根目录的 [本地开发环境](../../docs/本地开发环境.md)。

Swagger：`http://127.0.0.1:8081/swagger-ui/index.html`

## 配置

`src/main/resources/application.yml`，默认值只用于本地开发：

| 配置 | 默认 |
|---|---|
| `server.port` | `8081` |
| `spring.datasource.url` | `jdbc:mysql://127.0.0.1:3307/shike?...` |
| `spring.datasource.username` | `shike` |
| `spring.datasource.password` | 本机 dev 库密码 |
| `spring.data.redis.host` | `127.0.0.1` |
| `spring.data.redis.port` | `6379` |
| `app.jwt.secret` | 本地开发默认值，生产必须用 `JWT_SECRET` 覆盖 |
| `spring.profiles.active` | `dev` |

可用环境变量覆盖：`SERVER_PORT`、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_HOST`、`REDIS_PORT`、`JWT_SECRET`、`SPRING_PROFILES_ACTIVE`。

> `.mvn/maven.config` 把编译目标固定为 Java 21，避免本机全局 Maven profile 的 JDK 25 配置干扰。

## 演示账号

`dev` profile 启动时会幂等创建：

- 用户名：`demo`
- 密码：`ShikeDemo#2026`
- 演示个人资料：男，2004-01-01，175 cm，65 kg，轻度活动，目标为维持身材（缺少时自动补建）
- 今日演示记录：口水鸡 200g，320 kcal（热量来自百度实测的 160 kcal/100g）
- 管理后台账号：`admin` / `ShikeAdmin#2026`（`role=ADMIN`，本地 dev 自动创建）

## 已实现接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/health` | 健康检查 |
| POST | `/api/auth/register` | 注册并返回 JWT |
| POST | `/api/auth/login` | 登录 |
| POST | `/api/auth/logout` | 当前 JWT 加入 Redis 黑名单 |
| GET | `/api/auth/me` | 当前用户 |
| GET | `/api/profile` | 获取当前用户个人资料 |
| PUT | `/api/profile` | 保存个人资料（性别、出生日期、身高、体重、活动水平、目标类型） |
| GET | `/api/goals` | BMR/TDEE、推荐每日摄入与推荐营养目标（个人资料不完整时返回空结果） |
| GET | `/api/consult/advice` | 今日建议：摄入 − 基础代谢、维持 / 减肥 / 增肌三套运动方案（规则计算） |
| POST | `/api/consult` | AI 营养师单轮提问：带入今日记录调用 DeepSeek，成功才计次数 |
| POST | `/api/consult/nutrition-gaps` | 膳食指南技能：分析今日营养缺口并推荐具体食物，共享咨询额度与历史 |
| GET | `/api/consult/quota` | 今日 AI 咨询剩余次数 |
| GET | `/api/consult/history` | AI 咨询历史，支持 `page`、`size` |
| POST | `/api/recognition/analyze` | 上传图片（multipart 字段 `image`），返回菜品候选 |
| POST | `/api/records` | 新增记录：`foodId` 与 `recognitionId` 二选一，服务端重算营养 |
| GET | `/api/records` | 记录列表，支持 `date`、`page`、`size` |
| GET | `/api/goals` | 获取当前营养目标、系统推荐值、BMR / TDEE |
| PUT | `/api/goals` | 保存自动 / 手动营养目标（手动需填写热量、蛋白质、碳水、脂肪） |
| PUT | `/api/users/me` | 修改当前用户昵称 |
| POST | `/api/users/me/avatar` | 上传当前用户头像（multipart 字段 `avatar`，JPEG / PNG / WebP，最大 5 MB） |
| GET | `/uploads/**` | 公开读取头像等上传图片（由 `app.upload.dir` 映射） |

## 测试

```powershell
.\mvnw.cmd test
```

当前 79 个单元测试：JWT 签发/解析、非法 Token、登录错误密码、重复用户名、注册唯一键冲突、Redis 黑名单降级、404/403 异常映射、个人资料读取/保存与完整度判断、BMR/TDEE 与推荐目标计算、手动营养目标保存与校验、“今日建议”的「摄入 − 基础代谢」与三种目标运动方案、AI 咨询上下文组装、配额退还、失败日志、DeepSeek 请求与错误处理、自定义头像与昵称、膳食指南营养缺口技能，以及管理后台的用户管理、统计分类、反馈、更新日志、配置加密等模块。

## 图片识别与 LLM

`dev` profile 下：

- 识别默认 `app.recognition.mode=auto`：配置了 `BAIDU_API_KEY` / `BAIDU_SECRET_KEY` 时使用百度菜品识别 API，否则回退到 `MockRecognitionClient`，并在响应中返回 `demo=true`；
- AI 营养师默认 `app.llm.mode=auto`：配置了 `LLM_API_KEY` 时使用 DeepSeek 的 OpenAI 兼容接口（`LLM_BASE_URL` / `LLM_MODEL` 可覆盖），否则回退到 `MockLlmClient`；

真实识别密钥放置在仓库本地 `.secrets\baidu.env`，LLM 配置放在 `.secrets\llm.env`；启动脚本会自动加载到后端环境，两个目录都已加入 `.gitignore`，也可以直接使用同名环境变量。识别接口已实现图片格式/大小校验、Redis 按图片 SHA-256 缓存（7 天）、用户/全局日限流、`recognition_log` 审计与服务端营养重算；识别失败返回 `fallback=true`，不阻断后续手动流程。

AI 营养师为**单轮咨询**：后端先把今日记录、目标和资料完整度拼成 `TodaySummary`，再交给 DeepSeek 生成回答；用户问题只作为咨询内容。每天每位用户 10 次，只有调用成功才计数，无记录时直接返回引导语且不调用 LLM。每次调用（成功或失败）都写入 `consult_log`，包括上下文、模型、token 数、状态和错误信息，不保存密钥。

管理员（`role=ADMIN`）调用 AI 咨询**不限次数**；普通用户每日次数由网络配置里的 `consult.user-daily-limit` 控制（默认 10）。

膳食指南技能 `POST /api/consult/nutrition-gaps` 复用同一份今日摘要、每日额度和 `consult_log`：先说明哪些判断有数据依据、哪些是估算，再列出可能不足的营养素或食物类别，并针对每个缺口推荐具体食物本身（例如苹果、柠檬、草鱼、牛肋条、鸡腿、豆腐）。普通 AI 对话的系统提示词也加入了相同的膳食指南技能规则，AI 营养师页面有「分析今日营养缺口」快捷入口。

## 头像与营养目标

- 头像上传后保存到 `app.upload.dir`（默认 `./data/uploads`，相对于后端进程工作目录），数据库仅保存公开 URL；可用环境变量 `UPLOAD_DIR` 修改目录，用 `PUBLIC_BASE_URL` 设置生成 URL 的域名（本地默认 `http://127.0.0.1:8081`）。
- 手动营养目标保存在 `user_goal` 表；`GET /api/goals` 在有手动目标时返回 `targetMode=MANUAL` 和手动值，同时保留 `recommended` 推荐值；AI 营养师的咨询上下文也会优先使用手动目标。
- 手动目标校验范围：每日热量 800-6000 kcal，三大营养素 0.1-1000 g；不完整或越界返回 400。

## 管理后台

独立管理端 `apps/admin`（Vue3 + Element Plus + ECharts）挂在 `/api/admin/**`（仅管理员可访问），包含用户管理、在线状态、操作日志、统计分类、网络配置、用户反馈、更新日志和数据可视化。接口契约见 [docs/admin/admin-console-api.md](../../docs/admin/admin-console-api.md)。

“今日建议”仍是独立的规则计算：按当日 `diet_record` 汇总食物热量，减去个人资料计算的 BMR，再结合 TDEE 分别为「维持身材 / 减肥 / 增肌」生成可执行的运动方案与预计消耗。个人资料不完整或当天没有记录时会返回引导语，不会编造数据。
