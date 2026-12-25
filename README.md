# 食刻

大学生 AI 健康饮食助手。当前已完成 **Iteration 0**，并已接入“导入照片识别 → 候选确认 → 保存记录”：后端与 Web H5 骨架、JWT 登录、记录列表；手动记录 CRUD、分析与 AI 咨询按迭代计划继续。

## 先看这里

- [v0.1 技术定稿包（主文档）](docs/v0.1/食刻_v0.1技术定稿包.md)
- [Iteration 0 实施记录（含截图）](docs/v0.1/Iteration0-实施记录.md)
- [团队开发指南](docs/团队开发指南.md)
- [v0.1 材料索引](docs/v0.1/README.md)
- [接口契约 OpenAPI](docs/v0.1/openapi.yaml)
- [数据库 DDL](docs/v0.1/schema.sql)
- [后端 README](apps/server/README.md)
- [Web H5 README](apps/web/README.md)
- [本地开发环境说明](docs/本地开发环境.md)
- [百度菜品识别探测脚本](tools/baidu_probe.py)
- [LLM 连通性探测脚本](tools/llm_probe.py)
- [探测证据目录](docs/v0.1/evidence/README.md)

## 当前状态

- 技术方案、接口契约、数据库结构、页面清单、迭代计划已定稿；
- 课程约束已确认：**不必须微信小程序/App，允许代码由 AI 全权编写**；
- 本地 JDK 21 / Node / MySQL 8.0 / Redis 8 由根目录启动脚本自动准备；
- 百度接口实测：**只返回每 100g 热量，不返回蛋白质/碳水/脂肪**；
- DeepSeek 连通性验证通过；
- **Iteration 0 已完成**：后端 + Web H5 骨架、Flyway 迁移、登录/注册/退出、记录列表、mock 适配；
- **导入照片识别已接入**：相册选图 → 后端百度菜品识别 → 候选确认 → 后端重算并保存记录；未配置百度密钥时 dev 自动回退 mock，并在页面明确标注“演示模式”；
- 个人资料填写与保存已接入：`GET/PUT /api/profile`（性别、出生日期、身高、体重、活动水平、目标类型）；
- BMR/TDEE 能量估算已接入：`GET /api/goals` 返回 Mifflin-St Jeor BMR、TDEE、推荐每日摄入与推荐三大营养素目标；
- 仍待补齐：宏量营养素数据源、20–30 张校园评测照片、百度额度/付费状态。

## 快速运行

Windows 10/11 x64，在仓库根目录双击 `start-dev.cmd`，或执行：

```powershell
.\start-dev.cmd
```

脚本会按当前仓库路径自动准备缺失的 JDK / Node / MySQL / Redis，启动全部服务并打开
<http://127.0.0.1:5173>。首次运行需要联网下载约 470 MB 的便携依赖，之后复用缓存。
启动成功后命令行窗口会保持打开；需要停止全部服务时请运行 `stop-dev.cmd`。

停止服务：

```powershell
.\stop-dev.cmd
```

详细说明和手动命令见 [本地开发环境说明](docs/本地开发环境.md)。

演示账号：`demo` / `ShikeDemo#2026`。

## 启用真实 AI 照片识别

1. 复制 `docs\v0.1\templates\baidu.env.example` 到仓库本地 `.secrets\baidu.env`；
2. 填写 `BAIDU_API_KEY` 和 `BAIDU_SECRET_KEY`；
3. 重新运行 `start-dev.cmd`，启动脚本会自动把 `.secrets\baidu.env` 加载到后端环境。

配置完成后，首页“导入照片”会调用百度菜品识别 API。未配置密钥时不会伪造真实结果：后端使用 mock 候选，页面会显示“演示模式”提示；也可以通过环境变量 `RECOGNITION_MODE=mock|baidu|auto` 强制切换。

## 先阅读

1. [Iteration 0 实施记录](docs/v0.1/Iteration0-实施记录.md)
2. [技术定稿包第 0 节：决策摘要](docs/v0.1/食刻_v0.1技术定稿包.md#0-本版决策摘要)
3. [技术定稿包第 14 节：当前进度与下一步](docs/v0.1/食刻_v0.1技术定稿包.md#14-当前进度与下一步)
