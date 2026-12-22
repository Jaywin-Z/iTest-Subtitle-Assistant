plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.example.itestsubtitle"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.example.itestsubtitle"
        minSdk = 29
        targetSdk = 35
        versionCode = 4
        versionName = "0.4.0"
    }
}
dependencies {
    implementation("com.alphacephei:vosk-android:0.3.47")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("androidx.documentfile:documentfile:1.0.1")
}
