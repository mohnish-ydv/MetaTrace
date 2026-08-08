# Termux build

```bash
pkg update
pkg install openjdk-17 curl unzip git
termux-setup-storage
cd /storage/emulated/0/Download/MetaTrace-M3
./gradlew testDebugUnitTest assembleDebug
```

APK output:
`app/build/outputs/apk/debug/app-debug.apk`

If Android SDK is not configured locally, use the included GitHub Actions workflow; it installs API 36 and builds the APK automatically.
