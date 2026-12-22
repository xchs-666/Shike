# 食刻 Web H5

## 技术栈

- uni-app（Vue 3 + Vite + TypeScript）
- Pinia
- H5 优先；后续可评估编译微信小程序 / App

## 运行

```powershell
cd E:\食刻\apps\web
npm.cmd install
npm.cmd run dev:h5
```

前端：`http://127.0.0.1:5173`

后端需先运行在 `http://127.0.0.1:8081`。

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
| 记录列表 | `pages/records/records` | 已接后端，支持日期切换 |
| 分析 | `pages/analysis/analysis` | 占位，v0.5 接入 |
| 我的 | `pages/profile/profile` | 已接后端，支持退出 |

演示账号：`demo` / `ShikeDemo#2026`。

## 构建与检查

```powershell
npm.cmd run type-check
npm.cmd run build:h5
```

构建产物：`dist/build/h5`。

## 说明

- 先跑通登录与记录列表；拍照识别、手动新增记录、分析、AI 咨询按计划在后续迭代接入。
- 底部 tabBar 当前为文字版，未配置图标；后续可补。
- 详细的 Iteration 0 截图见 `docs/v0.1/Iteration0-实施记录.md`。
