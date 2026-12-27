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
| 首页 | `pages/index/index` | 已接后端，展示今日摄入概览与「手动营养目标」入口 |
| 导入照片识别 | `pages/recognition/recognition` | 已接后端：相册导入照片 → AI 候选 → 确认记录 |
| 记录列表 | `pages/records/records` | 已接后端，支持日期切换 |
| 今日建议 | `pages/consult/consult` | 已接后端：今日摄入 − 基础代谢，按维持 / 减肥 / 增肌推荐运动方案 |
| AI 营养师 | `pages/analysis/analysis` | 已接后端：基于今日记录与 DeepSeek 的单轮对话，展示咨询额度和历史 |
| 意见反馈 | `pages/feedback/feedback` | 已接后端：提交问题/建议并查看官方回复 |
| 营养目标 | `pages/goals/goals` | 已接后端：系统推荐 / 手动设置每日热量与三大营养素目标 |
| 中国居民膳食指南 | `pages/guideline/guideline` | 膳食宝塔图片、今日摄入概览、AI 营养缺口分析与具体食物推荐 |
| 我的 | `pages/profile/profile` | 已接后端：点击头像进入个人资料，查看 BMR/TDEE 能量估算、营养目标、反馈与退出 |
| 个人资料 | `pages/profile-edit/profile-edit` | 已接后端：自定义头像与昵称、健康资料填写保存 |

演示账号：`demo` / `ShikeDemo#2026`。

## 构建与检查

```powershell
npm.cmd run type-check
npm.cmd run build:h5
```

构建产物：`dist/build/h5`。

## 微信小程序

已支持 uni-app 微信小程序构建并验证通过：

```powershell
npm.cmd run build:mp-weixin
```

产物为 `dist/build/mp-weixin`。部署前需要填写真实 AppID、配置 `.env.production` 的 HTTPS API 域名并完成域名/隐私/备案等准备；完整清单见 [微信小程序部署准备](../../docs/miniprogram-deployment.md)。

## 说明

- 已跑通登录、记录列表、“导入照片识别 → 确认记录”、个人资料、今日建议和 AI 营养师。首页“今日建议”卡片进入规则计算的运动建议页；底部“AI 营养师”进入 DeepSeek 对话页。AI 咨询当前为单轮，不记住上一次对话；普通用户每日额度默认 10 次（管理后台可配置），管理员不限次。
- 「我的」页不直接展示个人资料表单，点击头像或首页头像进入个人资料页，可上传自定义头像（JPEG / PNG / WebP，最大 5 MB）和修改昵称；首页不再展示今日记录列表，改为「手动营养目标」入口，可在系统推荐与手动目标之间切换。
- 首页「手动营养目标」下方新增「中国居民膳食指南」入口，页面展示由本项目依据《中国居民膳食指南（2022）》整理的膳食宝塔示意图，自动按今日摄入与目标对比，并调用 AI 营养师分析营养缺口、推荐具体食物。相同记录会复用本机缓存，重新分析或记录变化时再占用一次 AI 咨询额度。
- AI 营养师页面新增常驻「分析今日营养缺口」技能入口。
- 识别页未配置百度密钥时会显示“演示模式”提示，不会把 mock 候选当作真实 AI 结果。
- 底部 tabBar 当前为文字版，未配置图标；后续可补。
- 详细的 Iteration 0 截图见 `docs/v0.1/Iteration0-实施记录.md`。
