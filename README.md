# 食刻

大学生 AI 健康饮食助手。当前已完成 **Iteration 0**，并已接入照片识别与确认、个人资料与自定义头像/昵称、BMR/TDEE、手动营养目标、今日建议、基于 DeepSeek 的对话式 AI 营养师和独立管理后台；手动记录 CRUD 与详细分析报表按迭代计划继续。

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
- [微信小程序部署准备](docs/miniprogram-deployment.md)
- [Android 本地安装版说明](apps/mobile/README.md)（安装包：[apps/mobile/releases/ShikeYouPu-android-local-v1.0.0.apk](apps/mobile/releases/ShikeYouPu-android-local-v1.0.0.apk)）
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
- BMR/TDEE 能量估算已接入：`GET /api/goals` 返回 Mifflin-St Jeor BMR、TDEE、推荐每日摄入与推荐三大营养素目标；`PUT /api/goals` 支持切换系统推荐 / 手动营养目标；
- 首页已移除“今日记录”列表，新增「手动营养目标」入口跳转到营养目标填写页；
- 个人资料已收起到「我的」页头像后面：点击头像进入个人资料页，支持自定义头像上传、自定义昵称和健康资料维护；
- **膳食指南与营养缺口技能已接入**：首页「中国居民膳食指南」入口展示膳食宝塔图片、今日摄入概览，并调用 AI 营养师按今日记录分析可能缺少的营养素、推荐具体食物（苹果、草鱼、鸡腿等）；普通 AI 对话也新增同样技能；
- 微信小程序已通过 uni-app 本地构建，部署清单见 [微信小程序部署准备](docs/miniprogram-deployment.md)；
- **Android 本地安装版已生成**：`apps/mobile` 使用 Capacitor 打包 H5，支持局域网后端和登录页服务器地址设置；已提交安装包 [ShikeYouPu-android-local-v1.0.0.apk](apps/mobile/releases/ShikeYouPu-android-local-v1.0.0.apk)，本地构建输出在 `dist/mobile/ShikeYouPu-android-local.apk`。手机与电脑需在同一 Wi-Fi，后端仍需运行在电脑上；
- **今日建议已接入**：独立规则计算，按“今日摄入 − 基础代谢”给出维持 / 减肥 / 增肌运动方案；
- **AI 营养师已接入 DeepSeek**：分析页支持单轮提问，仅使用今日饮食与目标数据；普通用户每日默认 10 次（管理后台可配置），管理员不限次，咨询记录持久化；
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

启动独立管理后台（需要后端已启动，管理端端口 5174）：

```powershell
.\start-admin.cmd
```

详细说明和手动命令见 [本地开发环境说明](docs/本地开发环境.md)。

演示账号：`demo` / `ShikeDemo#2026`。

管理后台账号：`admin` / `ShikeAdmin#2026`。

## 启用真实 AI 照片识别

1. 复制 `docs\v0.1\templates\baidu.env.example` 到仓库本地 `.secrets\baidu.env`；
2. 填写 `BAIDU_API_KEY` 和 `BAIDU_SECRET_KEY`；
3. 重新运行 `start-dev.cmd`，启动脚本会自动把 `.secrets\baidu.env` 加载到后端环境。

配置完成后，首页“导入照片”会调用百度菜品识别 API。未配置密钥时不会伪造真实结果：后端使用 mock 候选，页面会显示“演示模式”提示；也可以通过环境变量 `RECOGNITION_MODE=mock|baidu|auto` 强制切换。

## 启用 DeepSeek AI 营养师

在仓库本地 `.secrets\llm.env` 中配置：

```dotenv
LLM_BASE_URL=https://api.deepseek.com
LLM_API_KEY=你的DeepSeek密钥
LLM_MODEL=deepseek-chat
```

重新运行 `start-dev.cmd` 后会加载这些配置。未配置时 `app.llm.mode=auto` 会回退到 mock（页面显示“演示模式”）；也可用 `LLM_MODE=deepseek|mock` 强制切换。AI 营养师位于底部导航“AI 营养师”（原“分析”页），不再直接作为报表页；原“AI 营养师”运动建议已改名为“今日建议”。

## 管理后台

独立管理端 <http://127.0.0.1:5174>，包含用户管理（实时在线状态）、操作日志、用户统计分类、网络配置、用户反馈、更新日志和数据可视化。管理员 AI 咨询不限次，普通用户每日次数可在后台配置。接口契约见 [管理后台 API](docs/admin/admin-console-api.md)。

## 先阅读

1. [Iteration 0 实施记录](docs/v0.1/Iteration0-实施记录.md)
2. [技术定稿包第 0 节：决策摘要](docs/v0.1/食刻_v0.1技术定稿包.md#0-本版决策摘要)
3. [技术定稿包第 14 节：当前进度与下一步](docs/v0.1/食刻_v0.1技术定稿包.md#14-当前进度与下一步)
