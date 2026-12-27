# 食刻YouPu · Android 本地安装版

这是把现有 H5 打包成 Android 安装包的 Capacitor 外壳工程。后端仍然运行在电脑上，手机通过同一个 Wi-Fi 访问电脑的 `8081` 端口；APK 内置 H5 页面，不依赖 5173 前端开发服务。

## 直接安装

已提交到仓库的安装包：

```text
apps/mobile/releases/ShikeYouPu-android-local-v1.0.0.apk
```

在 GitHub 仓库页面打开该文件后点击 Download / Raw 即可下载；校验值见同目录的 `SHA256SUMS.txt`。本地重新构建输出在：

```text
dist/mobile/ShikeYouPu-android-local.apk
```

1. 在电脑仓库根目录运行 `.\start-dev.cmd`，保持后端和 MySQL / Redis 运行。首次启动后，启动脚本会打印当前局域网地址；后端会自动使用 `http://<电脑局域网 IP>:8081` 生成头像地址。
2. 手机和电脑连接同一个 Wi-Fi。把 APK 传到手机并安装；这是本地测试签名，Android 首次安装需要允许当前文件管理器/浏览器“安装未知应用”。
3. 打开「食刻YouPu」。如果电脑的 Wi-Fi 地址变化了，在登录页点「服务器：… 修改」，填写例如 `http://192.168.1.10:8081`，保存即可；「恢复默认」会回到 APK 构建时的地址。
4. 可以在手机浏览器先打开 `http://<电脑IP>:8081/api/health` 验证手机能访问后端，返回 `status: UP` 即正常。

本次构建使用的默认地址是 `http://192.168.207.220:8081`（构建时 WLAN 的 IPv4 地址）。换网络或路由器重新分配 IP 后，以电脑实际地址为准。

### 常见问题

- **一直提示网络错误**：确认后端已启动、手机和电脑在同一 Wi-Fi；Windows 防火墙需要允许 Java/8081 入站。部分公共 Wi-Fi 会开启客户端隔离，导致手机无法访问电脑。
- **头像不显示**：`start-dev.ps1` 会在后端启动前自动设置 `PUBLIC_BASE_URL=http://<当前局域网IP>:8081`；如果之前用旧地址上传过头像，重新上传一次即可。也可显式设置 `PUBLIC_BASE_URL` 后再启动。
- **电脑重启后地址变化**：直接在小程序登录页的服务器设置里改为新 IP，不需要重新打包。
- APK 是本地工具版，尚未上架应用商店，也没有接入微信一键登录。它不包含后端，必须能访问电脑上的 8081 服务才能登录和使用在线数据。

## 重新构建 APK

环境要求：Windows、Node 20+、JDK 21、Android SDK（已安装 platforms / build-tools）。本机已有 Android SDK 路径 `%LOCALAPPDATA%\Android\Sdk`。

```powershell
cd apps\mobile
npm.cmd install
npm.cmd run build:local
```

`npm run build:local` 会：

1. 自动检测默认 Wi-Fi 的 IPv4，设置 `VITE_API_BASE_URL=http://<IP>:8081` 和 `VITE_ALLOW_SERVER_OVERRIDE=true`，执行 H5 的 type-check 与 `build:h5`；
2. 把 H5 产物复制到 `apps/mobile/www`；
3. 执行 `cap sync android` 并写入 Gradle 镜像配置；
4. 用 Gradle Wrapper 执行 `assembleDebug`；
5. 把最终 APK 复制到 `dist/mobile/ShikeYouPu-android-local.apk` 并打印 SHA-256。

需要固定某个地址（例如部署到公网）时：

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts\build-local.ps1 -ApiBaseUrl https://api.example.com
```

只同步 H5（不构建 APK）时可手动执行 `apps/web` 的构建后复制到 `apps/mobile/www`，再运行 `npm.cmd exec cap sync android`。

## 工程说明

- `capacitor.config.json`：`appId = com.shike.youpu`、`appName = 食刻YouPu`；本地局域网使用 `androidScheme = http` 和 `cleartext = true`，仅适合局域网测试；正式发布建议改用 HTTPS。
- `android/app/src/main/java/com/shike/youpu/MainActivity.java`：处理 Android 物理返回键，优先回退 WebView 页面历史。
- `android/app/src/main/res/`：启动图标、自适应图标和启动页均来自 `branding/` 的最终 Logo。
- `scripts/apply-mirrors.mjs`：在当前网络无法直连 Google Maven 时，把阿里云 Maven 镜像放到 Gradle 构建依赖仓库的前面；依赖仍会按顺序尝试官方仓库。
- `android/gradle/wrapper/gradle-wrapper.properties`：使用 Gradle 8.14.3，AGP 8.13.0，compileSdk/targetSdk 36，minSdk 24（Android 7.0+）。
- `android/gradle.properties`：写入 `android.overridePathCheck=true`，因为仓库路径包含中文。
- 生成的 `www/`、`android/app/build/`、`android/local.properties` 等不提交；需要时由上面的构建步骤重新生成。

## 已验证

已在 Android 模拟器（Pixel 7 AVD）上安装并实际测试：

- 安装与启动、登录页显示最终 Logo、演示账号登录、进入首页；
- 首页头像显示（使用局域网 192.168.207.220 地址）；
- 打开「中国居民膳食指南」页，加载膳食宝塔图片和 AI 营养补充建议；
- Android 物理返回键从指南页回到首页（不再直接退出应用）；
- 点击「导入照片」后「选择照片」可打开系统图片选择器；
- 登录页显示并可使用「服务器地址」设置。
