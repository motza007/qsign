# QSign — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.qsign` (v1.0.0, `targetSdk 36`)
- **Signing Keystore:** `qsign-release-upload.jks` (`alias: upload_key`, SHA-256 `1C:ED:5E:8F:41:17:1C:FB:37:88:73:7B:92:69:57:50:A3:29:51:F0:4F:2F:ED:EF:4D:E2:36:65:55:37:BF:E9`)

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostSignLogicTest`):** `4 / 4 PASSED` (stroke clamping, multi-page placement filtering, per-page hit testing isolation, executive stamp presets, date format).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL` in 1m 12s (R8 minified + resource shrinking + `ic_app_logo_3d` + adaptive mipmaps).
   - `release_out/qsign-release.aab`: 4,218,814 bytes (`jarsigner -verify` exit 0).
   - `release_out/qsign-release.apk`: 2,422,103 bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Real-Device Install & Launch Check (`SM_G770F`, `adb-RF8N30L7JBE-qFTOoF._adb-tls-connect._tcp`):**
   - `adb install -r release_out/qsign-release.apk`: `Performing Streamed Install` -> `Success`.
   - `adb shell am start -n com.pmdeveloper.qsign/.MainActivity`: Started cleanly; `logcat` (`AndroidRuntime:E FATAL:E`) showed zero app crashes.
   - Note: Device physical keyguard lockscreen was engaged (`mDreamingLockscreen=true`), so interactive multi-page signing walkthrough requires user unlock.
4. **Store Assets Generated:** `icon_512.png`, `feature_graphic_1024x500.png`, `screen_01_en.png`, `screen_01_th.png`, `screen_02_en.png`, `screen_02_th.png` in `playstore_assets/`.
