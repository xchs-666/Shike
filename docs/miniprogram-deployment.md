# 微信小程序部署准备

更新日期：2026-12-27。本文是**部署准备清单**，不代表已经上传微信或完成生产部署。

> 如果先用手机体验、不想等小程序域名：仓库已提供 Android 本地安装版（Capacitor 壳）。安装和连接说明见 [Android 本地安装版说明](../apps/mobile/README.md)；它通过局域网连接电脑上的后端，APK 不依赖微信平台。

## 1. 当前已经准备好的部分

- `apps/web` 使用 uni-app + Vue3，可在不改页面的情况下构建微信小程序：
  ```powershell
  . .\scripts\env.ps1
  Set-Location apps\web
  npm.cmd run build:mp-weixin
  ```
- 本地构建已验证通过，产物在 `apps/web/dist/build/mp-weixin/`；页面包含登录、首页、记录、AI 营养师、膳食指南、营养目标、个人资料、反馈等。
- 微信小程序需要的 `project.config.json`、`app.json` 由 uni-app 自动生成。若 `manifest.json` 的 `mp-weixin.appid` 为空，生成的 appid 为 `touristappid`，只能用于开发工具预览，不能正式发布。
- 后端已提供手机号/用户名账号密码登录；**微信一键登录 / openid / unionid 绑定尚未接入**。现有账号密码登录可先用于内部体验版，是否满足正式审核按实际类目要求确认。
- 后台已预留 `wechat.app-id`、`wechat.app-secret`、`wechat.request-domain` 网络配置项；上线前可先在管理后台填写，或使用环境变量。AppSecret 只保存在服务端并加密，切勿放入小程序前端或仓库。
- 用户头像使用后端 `/uploads/**` 静态资源，数据库保存 `PUBLIC_BASE_URL` 生成的绝对地址，生产环境必须设置为 HTTPS 域名。

## 2. 上线前必须准备的外部条件

1. 在微信公众平台注册小程序，取得 **AppID**，把开发者/体验成员加入成员管理。
2. 为后端 API 准备 **HTTPS 域名**，完成 ICP 备案、证书配置；微信小程序不能请求 `localhost`、IP、HTTP 或带端口的地址。
3. 在「开发管理 → 开发设置 → 服务器域名」配置：
   - `request` 合法域名：`https://你的API域名`
   - `uploadFile` 合法域名：`https://你的API域名`（头像上传、菜品图片识别）
   - 如后续使用网络图片下载，补充 `downloadFile` 合法域名
4. 设置类目、主体信息、用户隐私保护指引（相册/相机用于头像和菜品照片；联系方式/反馈用于客服）。如果审核要求提供隐私政策或用户协议，需要在上线前放置可公开访问的链接。
5. 选择一个有公网入口的部署环境（云服务器 / 容器 / PaaS），可运行 JDK 21、MySQL 8、Redis 8。

## 3. 前端部署配置

1. 修改 `apps/web/src/manifest.json` 中 `mp-weixin.appid` 为真实 AppID（AppID 不是密钥，但建议不要使用演示账号的 AppID）。
2. 修改 `apps/web/.env.production`：
   ```dotenv
   VITE_API_BASE_URL=https://api.你的域名
   ```
   末尾不要加斜杠。此变量在构建时写入小程序代码，修改后必须重新构建。
3. 构建：
   ```powershell
   . .\scripts\env.ps1
   Set-Location apps\web
   npm.cmd run build:mp-weixin
   ```
4. 打开微信开发者工具 → 导入项目 → 目录选择 `apps/web/dist/build/mp-weixin`，使用真实 AppID；在详情里确认 AppID 与项目名称。
5. 预览/真机调试通过后，在微信开发者工具中上传代码，再到微信公众平台提交体验版/正式版审核。
6. H5 与小程序共用 `VITE_API_BASE_URL` 时会使用同一接口域名；若需要分开构建，可分别在构建前修改 `.env.production`，或使用 CI 环境变量注入。H5 产物为 `apps/web/dist/build/h5`。

### 导入时报「在项目根目录未找到 app.json」？

说明微信开发者工具导入的是仓库根目录（`E:\食刻`）或 `apps/web`，而不是编译产物。uni-app 的微信小程序目录只在构建后生成：

```powershell
cd apps\web
npm.cmd run build:mp-weixin
```

然后在微信开发者工具中选择「导入项目」，目录必须是：

```text
apps\web\dist\build\mp-weixin
```

这个目录里才有 `app.json`、`app.js`、`pages/` 和 `project.config.json`。不要直接导入仓库根目录；误导入时开发者工具会在根目录生成 `project.config.json` / `project.private.config.json`，它们已加入忽略规则，正确导入前可以删除。

> 不要提交 `.secrets/`、微信 AppSecret、生产数据库密码、JWT 密钥或真实用户数据。`.env.production` 里只放公开的 API 域名。

### 本地预览时的控制台提示

- `图片链接 http://192.168... 不再支持 HTTP 协议，请升级到 HTTPS`：微信开发者工具的图片组件不接受 HTTP 图片。备案完成前用 HTTP 局域网后端预览时，头像会自动回退为应用 Logo；换成 HTTPS 的 `PUBLIC_BASE_URL` 后，同一份代码会显示真实头像。这是预览限制，不影响正式上线。
- `[渲染层错误] Listener added for a 'DOMNodeRemoved' mutation event...` 以及 `WAWorker.js ... reportRealtimeAction:fail not support`：是微信开发者工具/调试基础库的渲染层提示，应用构建产物里没有 DOM 事件监听代码。可在开发者工具右上角「详情 → 本地设置 → 调试基础库」切换到较稳定的旧版本，或清理编译缓存后重试；如果页面预览和真机调试正常，可以忽略。
- `text 组件包含长文本，可以考虑添加 user-select 属性`：只是可选中文本的建议，相关长文本已加 `user-select`。

## 4. 后端生产环境配置

推荐使用 `SPRING_PROFILES_ACTIVE=prod`，该 profile 不会运行 `DemoDataInitializer`，因此不会创建演示账号和默认管理员。

至少设置以下环境变量：

| 变量 | 用途 / 建议 |
|---|---|
| `SPRING_PROFILES_ACTIVE=prod` | 关闭演示数据初始化，生产必须设置 |
| `SERVER_PORT=8081` | 后端端口，由 Nginx/网关对外提供 HTTPS |
| `DB_URL` | MySQL JDBC URL，例如 `jdbc:mysql://内网地址:3306/shike?...` |
| `DB_USERNAME` / `DB_PASSWORD` | 生产数据库账号，使用强密码 |
| `REDIS_HOST` / `REDIS_PORT` | 生产 Redis，建议仅内网可达或设置认证 |
| `JWT_SECRET` | 至少 32 字节的随机密钥，不能使用默认开发值 |
| `SYSTEM_CONFIG_MASTER_KEY` | 网络配置中密钥加密的主密钥，至少 32 字节；上线后不要随意更换，否则历史密文无法解密 |
| `PUBLIC_BASE_URL=https://api.你的域名` | 生成头像等公网地址 |
| `UPLOAD_DIR=/var/lib/shike/uploads` | 挂在持久化磁盘，不要用临时目录 |
| `LLM_MODE=auto`、`LLM_API_KEY`、`LLM_BASE_URL`、`LLM_MODEL` | DeepSeek 等 LLM 配置；也可上线后在管理后台网络配置里写入 |
| `BAIDU_API_KEY`、`BAIDU_SECRET_KEY` | 百度菜品识别（不填则回退 mock，仅适合演示） |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | 若同时部署 H5/管理端，填入逗号分隔的来源，例如 `https://h5.example.com,https://admin.example.com`；小程序本身不走 CORS |

构建与运行示例（按实际服务器路径调整）：

```powershell
. .\scripts\env.ps1
Set-Location apps\server
.\mvnw.cmd -B -DskipTests package
# 生产服务器上用 JDK 21 运行 target 下的可执行 jar，环境变量由 systemd / 容器注入
```

部署前检查：

- 使用 HTTPS，证书有效；Nginx/网关把 `/api/`、`/uploads/` 转发到后端；上传大小至少允许 7 MB（菜品图片 multipart 当前最大 6 MB，头像限制 5 MB）。
- 首次启动 Flyway 会创建/升级表，确认备份策略。
- 生产不要使用 dev 的演示管理员 `admin / ShikeAdmin#2026`。需要一个管理员时：先通过小程序/H5 注册一个强密码账号，再在数据库中将其 `role` 改为 `ADMIN`：
  ```sql
  UPDATE app_user SET role = 'ADMIN' WHERE username = '你的管理员账号';
  ```
  之后登录管理端（`apps/admin` 需另行部署到可访问的 HTTPS 地址，端口 5174 只用于本地开发）。
- 管理后台的网络配置里，`llm.*`、`baidu.*`、`consult.user-daily-limit` 可即时生效；`cors.*`、`upload.*`、`wechat.*` 目前保存后需要重启后端生效（小程序上线以环境变量/配置文件为准）。
- 上传目录要定期备份；头像替换会删除旧文件，不要对上传目录做会丢数据的临时挂载。

## 5. 上线前剩余工作（当前尚未完成）

- [ ] 真实小程序 AppID、生产 HTTPS API 域名和备案（需要你的账号信息与服务器）。
- [ ] 若正式版需要微信一键登录：实现 `code2session`、openid/unionid 绑定及相应数据库/后台配置。当前只有账号密码登录。
- [ ] 生产环境部署后端、MySQL、Redis、管理后台，配置证书、域名和备份。
- [ ] 微信隐私保护指引/用户协议、必要的主体与类目材料；真机测试与审核。
- [ ] 在小程序管理端把 `https://你的API域名` 加入 request/uploadFile 合法域名，并用真机确认头像上传、图片识别和 AI 营养师都能访问。
- [ ] 正式发布前把演示数据、测试账号和测试日志清理掉，并关闭开发环境的调试入口。

## 6. 本地验证参考

- 小程序构建：`npm.cmd run build:mp-weixin`（本次已通过）。
- H5 构建：`npm.cmd run build:h5`（本次已通过）。
- 后端测试：`.\mvnw.cmd -B test`（当前 79 个测试通过）。
- 真实 API 联调：已用演示账号在本地验证 `/api/consult/nutrition-gaps` 返回营养缺口和具体食物建议，并验证 H5 膳食指南页自动分析、同记录缓存不重复消耗额度。
