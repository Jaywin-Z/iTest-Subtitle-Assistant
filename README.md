# iTest 听力字幕助手（Android）v5.2.0

面向英语听力练习的 Android 辅助字幕工具。保留 Vosk 本地英语识别，并新增设备端离线英译中字幕翻译、可选在线翻译及可拖动缩放悬浮窗。支持 Android 10（API 29）及以上设备。

## v5.2.0 更新

- 保留已经实测可用的 Vosk 本地英文识别和系统内部音频捕获流程。
- 中文翻译默认使用 Google ML Kit 设备端英中模型：首次下载模型需要网络，下载完成后可在设备本地翻译。
- 在线翻译作为可选模式，默认关闭；手动开启后只发送识别完成的英文字幕文本，不上传原始音频。
- 可单独开启/关闭在线翻译；关闭后使用本地翻译。
- 联网语音识别仍是独立预留功能，v5.2.0 不会自动上传音频，也不会因为开启在线翻译而上传音频。
- 修复 Java/Kotlin JVM target 不一致：Java 与 Kotlin 均统一为 JVM 17，解决此前 `compileDebugJavaWithJavac (1.8)` 与 `compileDebugKotlin (17)` 冲突。
- 悬浮窗支持拖动标题栏移动、右下角拖动缩放，并记忆位置和大小；提供小/中/大预设。
- GitHub Actions 构建产物名称更新为 v5.2.0。

## 功能

- Android 系统内部播放音频捕获（需 Android 10+，且被捕获应用允许系统播放捕获）。
- Vosk 本地英语语音识别；音频默认只在设备本地处理。
- 本地英译中字幕翻译：ML Kit 模型下载完成后在设备端运行；可选在线英译中仅发送识别出的英文文本。
- 悬浮字幕、拖动位置、右下角自由缩放、小/中/大尺寸预设、字体大小/颜色/透明度设置。
- 每条英文字幕单独复制、一键复制全部英文字幕、TXT 导出。
- 本地字幕历史记录。

## 本地翻译与在线翻译设置

- 默认使用 ML Kit 本地英中翻译。首次使用时需要网络下载英中模型；完成后可离线翻译。
- 在线翻译默认关闭。只有手动打开“使用在线翻译”并配置 HTTPS 服务地址/API Key 后，才会向服务发送识别出的英文字幕文本。

## 在线翻译设置

1. 仅当你要使用在线翻译时，打开“使用在线翻译（发送英文字幕文本）”；默认建议保持关闭并使用本地翻译。
2. 点击“在线翻译服务设置（地址 / API Key）”。
3. 填入你信任的、兼容 LibreTranslate API 的 HTTPS 服务地址，例如服务商提供的 API 根地址；不要把 `/translate` 重复填入地址末尾。
4. 服务需要 API Key 时填写密钥；不需要时留空。
5. 点击“测试翻译”验证服务，或保存后开始听力。

接口约定：`POST {endpoint}/translate`，表单字段 `q`、`source=en`、`target=zh`、`format=text`，可选 `api_key`；响应 JSON 包含 `translatedText`。

**注意：** 服务商地址和 API Key 需由用户向服务商申请；本版本不预置公共翻译服务器地址，避免默认服务因缺少 API Key 返回 HTTP 400。若服务要求 API Key，需自行向服务提供方申请。API Key 保存在本机应用私有偏好设置中，不写入 Git 仓库；请只配置可信服务。在线翻译服务会接收到英文字幕文本，具体留存政策以该服务提供方为准。

## 隐私与联网规则

- 默认英语识别使用本地 Vosk，不上传音频。
- 本地翻译在设备端处理英文文本；在线翻译只发送已经识别出的英文文本，不发送录音/音频流。
- 在线翻译默认关闭；关闭后不再发送后续字幕文本，已发出的请求无法由本应用撤回。
- 在线语音识别未接入。应用中的“联网语音识别”开关目前明确标注为尚未接入，不会上传音频。
- 系统音频捕获必须由用户通过 Android 系统授权弹窗启动；应用不能静默开启。

## 重要限制

1. 系统音频捕获只对允许被捕获的应用音频生效；若目标应用设置了禁止捕获策略，可能无法获得声音。
2. 不保证所有小米/Redmi 系统版本都允许后台悬浮窗或系统音频捕获；请按系统提示授予权限，并按需设置后台运行权限。
3. 本工具用于学习、复习和无障碍辅助，请遵守所在课程、考试及平台规则。
4. 本项目是源码和 CI 构建配置，不包含已验证的 APK。必须由 GitHub Actions 或 Android Studio 编译生成 APK。

## 导入 Vosk 英语模型

1. 下载并解压 `vosk-model-small-en-us-0.15`（或兼容的英文 Vosk 模型）。
2. 在应用中点击“选择英语模型文件夹”。
3. 选择解压后的模型根目录（目录中应能看到 `am`、`conf`、`graph`、`ivector` 等子目录）。
4. 应用会将模型复制到自己的私有目录 `Android/data/com.example.itestsubtitle/files/vosk-model-en`。

仓库不包含模型文件。升级安装 v5.2.0 时请直接覆盖安装，不要先卸载旧版本，以免删除应用私有目录中的模型文件和设置。

## GitHub Actions 自动构建

1. 将 ZIP 解压，把其中全部文件（包括隐藏目录 `.github`）上传到 GitHub 仓库根目录，覆盖旧版本项目文件。
2. 提交到 `main` 或 `master` 分支。
3. 打开仓库的 **Actions → Android Build**。
4. 构建成功后打开该次运行页面底部的 **Artifacts**，下载 `iTest-Subtitle-Assistant-v5.2.0-debug-apk`。
5. 将 APK 传到 Android 手机安装。升级时直接覆盖安装。

也可以在 Actions 页面手动运行 `Android Build` 工作流。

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
