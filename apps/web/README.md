# 食刻 Web H5

## 技术栈

- uni-app（Vue 3 + Vite + TypeScript）
- Pinia
- H5 优先；后续可评估编译微信小程序 / App

## 运行

推荐在仓库根目录运行一键脚本，它会按需安装依赖并启动后端和前端：

```powershell
.\start-dev.cmd
```

也可以单独启动前端（后端需已在 `http://127.0.0.1:8081` 运行）：

```powershell
. ..\..\scripts\env.ps1
npm.cmd ci
npm.cmd run dev:h5
```

前端：`http://127.0.0.1:5173`

更多说明见仓库根目录的 [本地开发环境](../../docs/本地开发环境.md)。

## 配置

`.env.development`：

```dotenv
VITE_API_BASE_URL=http://127.0.0.1:8081
```

## 页面

| 页面 | 路径 | 状态 |
|---|---|---|
| 登录/注册 | `pages/login/login` | 已接后端 |
| 首页 | `pages/index/index` | 已接后端，展示今日记录 |
| 导入照片识别 | `pages/recognition/recognition` | 已接后端：相册导入照片 → AI 候选 → 确认记录 |
| 记录列表 | `pages/records/records` | 已接后端，支持日期切换 |
| 今日建议 | `pages/consult/consult` | 已接后端：今日摄入 − 基础代谢，按维持 / 减肥 / 增肌推荐运动方案 |
| AI 营养师 | `pages/analysis/analysis` | 已接后端：基于今日记录与 DeepSeek 的单轮对话，展示咨询额度和历史 |
| 意见反馈 | `pages/feedback/feedback` | 已接后端：提交问题/建议并查看官方回复 |
| 我的 | `pages/profile/profile` | 已接后端，支持个人资料填写保存、BMR/TDEE 能量估算与退出 |

演示账号：`demo` / `ShikeDemo#2026`。

## 构建与检查

```powershell
npm.cmd run type-check
npm.cmd run build:h5
```

构建产物：`dist/build/h5`。

## 说明

- 已跑通登录、记录列表、“导入照片识别 → 确认记录”、个人资料、今日建议和 AI 营养师。首页“今日建议”卡片进入规则计算的运动建议页；底部“AI 营养师”进入 DeepSeek 对话页。AI 咨询当前为单轮，不记住上一次对话，每日额度为 10 次。
- 识别页未配置百度密钥时会显示“演示模式”提示，不会把 mock 候选当作真实 AI 结果。
- 底部 tabBar 当前为文字版，未配置图标；后续可补。
- 详细的 Iteration 0 截图见 `docs/v0.1/Iteration0-实施记录.md`。
