# iTest 听力字幕助手（Android）v0.4.0

面向英语听力练习的 Android 辅助字幕原型。支持 Android 10（API 29）及以上设备，优先在本机完成英语语音识别，并可显示悬浮字幕。

## v0.4.0 更新

- 版本号升级至 `0.4.0`（versionCode 4）。
- 加强 MediaProjection 授权数据读取与异常处理，兼容 Android 13+ 的类型化 Parcelable API。
- 音频录制器增加初始化、录制状态和缓冲区检查，遇到系统音频捕获中断时提示重新授权。
- 清理录音线程和 AudioRecord 资源，减少停止监听时的资源残留。
- 调整音频捕获用途过滤，仅匹配媒体与游戏音频，不再请求未知用途。
- 更新 GitHub Actions 工作流，构建成功自动上传 APK，失败时上传诊断信息。
- 更明确地说明联网识别尚未接入：当前不会上传音频；翻译模型首次下载需要网络。

## 功能

- Android 系统内部播放音频捕获（需 Android 10+，且被捕获应用允许系统播放捕获）。
- Vosk 本地英语语音识别。
- ML Kit 英译中翻译（设备端翻译模型；首次下载模型需要网络/Wi-Fi）。
- 悬浮字幕、拖动位置、字体大小/颜色/透明度设置。
- 每条英文字幕复制、一键复制全部英文字幕、TXT 导出。
- 本地字幕历史记录。

## 重要限制

1. 这不是破解或绕过 iTest/考试平台限制的工具。系统音频捕获只对允许被捕获的应用音频生效；若目标应用设置了禁止捕获策略，可能无法获得声音。
2. 不保证所有小米/Redmi 系统版本都允许后台悬浮窗或系统音频捕获；请按系统提示授予权限，并将应用加入必要的后台运行白名单。
3. 当前没有配置任何在线语音识别服务。联网识别开关是预留项，不会上传音频。翻译使用 ML Kit 的设备端模型，首次下载需要网络。
4. 当前项目是源码和 CI 构建配置，不包含已验证的 APK。APK 需由 GitHub Actions 或 Android Studio 编译生成。
5. 请将本工具用于学习、复习和无障碍辅助，并遵守所在课程、考试及平台规则。

## 导入 Vosk 英语模型

1. 下载并解压 `vosk-model-small-en-us-0.15`（或兼容的英文 Vosk 模型）。
2. 在应用中点击“选择英语模型文件夹”。
3. 选择解压后的模型根目录（目录中应能看到 `am`、`conf`、`graph` 等子目录）。
4. 应用会将模型复制到自己的私有目录 `Android/data/com.example.itestsubtitle/files/vosk-model-en`。

模型文件体积较大，仓库不包含模型本身。请从 Vosk 官方模型页面获取模型，并遵守其许可条款。

## GitHub Actions 自动构建

1. 将 ZIP 解压，把其中全部文件（包括隐藏目录 `.github`）上传到 GitHub 仓库根目录。
2. 提交到 `main` 或 `master` 分支。
3. 打开仓库的 **Actions → Android Build**。
4. 构建成功后打开该次运行页面底部的 **Artifacts**，下载 `iTest-Subtitle-Assistant-v0.4.0-debug-apk`。
5. 将 APK 传到 Android 手机安装。安装前可能需要允许浏览器或文件管理器安装未知来源应用。

也可以在仓库 Actions 页面手动运行 `Android Build` 工作流。

## Android Studio 本地构建

- Android Studio（支持 AGP 8.7.3）
- JDK 17
- Android SDK Platform 35、Build Tools 35.0.0
- Gradle 8.9

打开项目根目录，等待 Gradle 同步后运行 `app`。命令行构建：

```bash
gradle --no-daemon :app:assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`。

## 权限说明

- 悬浮窗：用于在其他应用上方显示字幕。
- 系统音频捕获授权：由 Android 系统弹窗逐次授权；应用不能静默开启。
- 前台服务通知：表示字幕捕获正在运行，可从通知或应用内停止。

## 项目结构

```text
.github/workflows/android-build.yml
app/src/main/AndroidManifest.xml
app/src/main/java/com/example/itestsubtitle/
  MainActivity.kt
  CaptureService.kt
  OverlayService.kt
  SubtitleStore.kt
  TranslationEngine.kt
```
