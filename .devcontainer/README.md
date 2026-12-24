# Android development container

Open this folder in VS Code and select **Dev Containers: Reopen in Container**.
The host needs a running Docker-compatible container engine and the VS Code Dev
Containers extension. The image currently targets x86-64.

The container includes JDK 17, Gradle 8.13, Android SDK command-line tools,
platform-tools, API 36 and build-tools 35.0.0 and 36.0.0, plus `apkanalyzer`, `aapt`,
`apktool`, and `jadx` for examining the supplied APK. Android SDK licenses are
accepted during the image build. The SDK versions are a starting point, not a
decision about the new app's minimum or target Android version. Additional SDK
packages can be installed with `sdkmanager`.

For example:

```sh
apkanalyzer manifest application-id ecanvas-lite.apk
apktool d -o /tmp/ecanvas-decoded ecanvas-lite.apk
jadx -d /tmp/ecanvas-jadx ecanvas-lite.apk
```

Once an Android project exists, use its Gradle wrapper (`./gradlew`) so builds
use the version specified by that project. The installed Gradle is available
for initial setup. The container does not include an emulator or automatically
expose USB devices. Run an emulator on the host or configure device access
separately; `adb devices` inside the container will not automatically see host
devices. Avoid exposing an unauthenticated ADB server to untrusted networks.
