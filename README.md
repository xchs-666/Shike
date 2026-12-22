# 食刻

大学生 AI 健康饮食助手。当前已完成 **Iteration 0**：后端与 Web H5 骨架、JWT 登录、记录列表与 mock 适配；拍照识别、手动记录 CRUD、分析与 AI 咨询按迭代计划继续。

## 先看这里

- [v0.1 技术定稿包（主文档）](docs/v0.1/食刻_v0.1技术定稿包.md)
- [Iteration 0 实施记录（含截图）](docs/v0.1/Iteration0-实施记录.md)
- [团队开发指南](docs/团队开发指南.md)
- [v0.1 材料索引](docs/v0.1/README.md)
- [接口契约 OpenAPI](docs/v0.1/openapi.yaml)
- [数据库 DDL](docs/v0.1/schema.sql)
- [后端 README](apps/server/README.md)
- [Web H5 README](apps/web/README.md)
- [本地开发环境说明](dev-env/README.md)
- [百度菜品识别探测脚本](tools/baidu_probe.py)
- [LLM 连通性探测脚本](tools/llm_probe.py)
- [探测证据目录](docs/v0.1/evidence/README.md)

## 当前状态

- 技术方案、接口契约、数据库结构、页面清单、迭代计划已定稿；
- 课程约束已确认：**不必须微信小程序/App，允许代码由 AI 全权编写**；
- 本地 JDK 21 / MySQL 8.0 / Redis 8 已安装到 `E:\食刻\dev-env`；
- 百度接口实测：**只返回每 100g 热量，不返回蛋白质/碳水/脂肪**；
- DeepSeek 连通性验证通过；
- **Iteration 0 已完成**：后端 + Web H5 骨架、Flyway 迁移、登录/注册/退出、记录列表、mock 适配；
- 仍待补齐：宏量营养素数据源、20–30 张校园评测照片、百度额度/付费状态。

## 快速运行

```powershell
# 1. 启动本地 MySQL / Redis
powershell -NoProfile -ExecutionPolicy Bypass -File E:\shike-dev-env\start-dev.ps1

# 2. 启动后端（8081）
. E:\shike-dev-env\env.ps1
cd E:\食刻\apps\server
.\mvnw.cmd spring-boot:run

# 3. 启动前端（5173）
cd E:\食刻\apps\web
npm.cmd run dev:h5
```

演示账号：`demo` / `ShikeDemo#2026`。

## 先阅读

1. [Iteration 0 实施记录](docs/v0.1/Iteration0-实施记录.md)
2. [技术定稿包第 0 节：决策摘要](docs/v0.1/食刻_v0.1技术定稿包.md#0-本版决策摘要)
3. [技术定稿包第 14 节：当前进度与下一步](docs/v0.1/食刻_v0.1技术定稿包.md#14-当前进度与下一步)
