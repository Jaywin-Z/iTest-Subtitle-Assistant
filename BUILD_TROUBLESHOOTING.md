# Build troubleshooting

## JVM target mismatch

If Gradle reports:

`Inconsistent JVM-target compatibility detected for tasks 'compileDebugJavaWithJavac' (1.8) and 'compileDebugKotlin' (17)`

The v5.2.0 project sets both Java `sourceCompatibility`/`targetCompatibility` and Kotlin `jvmTarget` to `17` in `app/build.gradle.kts`. Keep JDK 17 in GitHub Actions (`actions/setup-java` `java-version: '17'`). Do not set Java target to 1.8.

## SDK / Gradle

Use JDK 17, Android SDK Platform 35, Build Tools 35.0.0, and Gradle 8.9. The workflow installs these automatically.

## Online translation unavailable

Check the HTTPS endpoint, API key, service quota, and whether the provider implements the LibreTranslate-compatible `/translate` request/response contract. The app continues to keep and display the English subtitles when translation fails.

## ML Kit offline translation
The English-to-Chinese model is downloaded on first use. Internet access is needed once to download the model. After a successful download, translation is performed on-device. If the download fails, check network access and retry. Online translation is a separate opt-in mode and is disabled by default.

## Overlay resizing
Drag the overlay title row to move it. Drag the bottom-right resize grip to change width and height. Use the app's overlay size menu to reset to small, medium, or large presets.
