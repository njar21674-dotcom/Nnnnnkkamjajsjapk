# Smart Remote Pro – APK Generation Instructions

## 1. Debug APK (Installable on Any Android Device)
Run from the project root:
```bash
gradle :app:assembleDebug
```
Output APK path:
`app/build/outputs/apk/debug/app-debug.apk`

## 2. Release APK / App Bundle (AAB)
Set signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`), then run:
```bash
gradle :app:assembleRelease
# or for Google Play App Bundle:
gradle :app:bundleRelease
```

## 3. Unit & Robolectric Tests
```bash
gradle :app:testDebugUnitTest
```

## 4. Automated CI Builds
Every push or pull request to `main` / `master` triggers `.github/workflows/android-apk.yml`, which runs all Robolectric tests and uploads `smart-remote-pro-debug-apk`.
