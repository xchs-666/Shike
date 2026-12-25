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
| GET | `/api/consult/advice` | AI 营养师今日建议：摄入 − 基础代谢、维持 / 减肥 / 增肌三套运动方案 |
| POST | `/api/recognition/analyze` | 上传图片（multipart 字段 `image`），返回菜品候选 |
| POST | `/api/records` | 新增记录：`foodId` 与 `recognitionId` 二选一，服务端重算营养 |
| GET | `/api/records` | 记录列表，支持 `date`、`page`、`size` |

## 测试

```powershell
.\mvnw.cmd test
```

当前 29 个单元测试：JWT 签发/解析、非法 Token、登录错误密码、重复用户名、注册唯一键冲突、Redis 黑名单降级、404/403 异常映射、个人资料读取/保存与完整度判断、BMR/TDEE 与推荐目标计算、AI 营养师「摄入 − 基础代谢」与三种目标运动方案。

## Mock 适配

`dev` profile 下：

- 识别默认 `app.recognition.mode=auto`：配置了 `BAIDU_API_KEY` / `BAIDU_SECRET_KEY` 时使用百度菜品识别 API，否则回退到 `MockRecognitionClient`，并在响应中返回 `demo=true`；
- `LlmClient` → `MockLlmClient`

真实识别密钥放置在仓库本地 `.secrets\baidu.env`（启动脚本会自动加载，已加入 `.gitignore`），也可直接使用同名环境变量。识别接口已实现图片格式/大小校验、Redis 按图片 SHA-256 缓存（7 天）、用户/全局日限流、`recognition_log` 审计与服务端营养重算；识别失败返回 `fallback=true`，不阻断后续手动流程。v0.5 会接真实 LLM。

AI 营养师当前采用**规则计算**而非外部 LLM：按当日 `diet_record` 汇总食物热量，减去个人资料计算的 BMR，再结合 TDEE 分别为「维持身材 / 减肥 / 增肌」生成可执行的运动方案与预计消耗。个人资料不完整或当天没有记录时会返回引导语，不会编造数据。
