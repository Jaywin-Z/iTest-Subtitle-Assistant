# Changelog

## 5.2.0
- Add offline-first English-to-Chinese translation using on-device ML Kit.
- Make online translation opt-in and disabled by default; remove the unreliable prefilled LibreTranslate endpoint.
- Add draggable overlay positioning, bottom-right resizing, persisted dimensions and small/medium/large presets.
- Preserve Vosk local speech recognition, English subtitle copy/export and Jyan creator credit.
- Keep Java and Kotlin JVM targets aligned to 17.

## 5.0.0
- Switch English-to-Chinese subtitle translation to a configurable online LibreTranslate-compatible HTTPS API.
- Send recognized English text only; never upload captured audio for translation.
- Keep online speech recognition separate and unimplemented.
- Align Java and Kotlin compilation targets to JVM 17.
- Update CI artifact and diagnostic names.

## 0.4.0
- Harden MediaProjection authorization, AudioRecord initialization and cleanup.
- Improve capture failure messages and Android 13+ intent parcelable handling.
- Add GitHub Actions APK artifact workflow.
