# Android development container

Open this folder in VS Code and select **Dev Containers: Reopen in Container**.
The host needs a running Docker-compatible container engine and the VS Code Dev
Containers extension. The image currently targets x86-64.

The container includes JDK 17, Gradle 8.13, Android SDK command-line tools,
platform-tools, API 36 and build-tools 35.0.0 and 36.0.0, plus `actionlint`,
`apkanalyzer`, `aapt`, `apktool`, and `jadx`. Android SDK licenses are
accepted during the image build. The SDK versions are a starting point, not a
decision about the new app's minimum or target Android version. Additional SDK
packages can be installed with `sdkmanager`.

For example:

```sh
apkanalyzer manifest application-id ecanvas-lite.apk
apktool d -o /tmp/ecanvas-decoded ecanvas-lite.apk
jadx -d /tmp/ecanvas-jadx ecanvas-lite.apk
```

Use the project Gradle wrapper (`./gradlew`) so builds use the version specified
by the project. The default container does not include an emulator or
automatically expose USB devices. Run an emulator on the host or configure
device access separately; `adb devices` inside the container will not
automatically see host devices. Avoid exposing an unauthenticated ADB server to
untrusted networks.

## WSL and Podman emulator (optional)

The **Pixelstitch Android (WSL emulator)** dev-container configuration installs
the Android emulator and an Android 8.0 x86-64 system image. It passes `/dev/kvm`
and the WSLg X11 socket into the container; use it only in a trusted workspace.
The default configuration remains available for other environments.

Before opening the container, check in a WSL terminal outside the container:

```sh
test -r /dev/kvm && test -w /dev/kvm && echo "KVM accessible"
test -S /mnt/wslg/.X11-unix/X0 && echo "WSLg display available"
```

Both checks need to succeed. The Podman user needs access to `/dev/kvm`; the
configuration uses Podman's `--group-add=keep-groups`, which requires the `crun`
runtime. If Podman runs in a separate WSL distribution, the device and socket
must be available to that distribution. Hardware virtualization and nested
virtualization must be enabled on the host.

In VS Code, choose **Dev Containers: Reopen in Container**, select
**Pixelstitch Android (WSL emulator)**, and allow the image to rebuild. Then,
in the container terminal, create an Android virtual device once and start it:

```sh
avdmanager create avd -n pixelstitch-api26 -k 'system-images;android-26;google_apis;x86_64'
emulator -accel-check
emulator -avd pixelstitch-api26 -accel on -gpu swiftshader
```

Once Android has finished booting, open another container terminal and install
the app:

```sh
./gradlew assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.pixelstitch/.MainActivity
```

For an English-language Android 8 emulator, `./gradlew loadMetroid` builds and
installs the app, copies the repository-root `Metroid.bmp` to Pictures, and
selects it in the image import dialog. The image must already exist locally.
The task replaces `/sdcard/Pictures/Metroid.bmp` and restarts the app, so
unfinished dialog entries are lost; stored projects are not cleared. Keep the
emulator unlocked and avoid interacting with it while the task runs. If more
than one emulator is connected, set `ANDROID_SERIAL` to the desired emulator.

The emulator must appear as `device` in `adb devices` before installation.
Keep the emulator terminal open while using it. Emulator data lives in the
container user's home directory and can be lost if the container is rebuilt or
removed; do not rely on it as the only copy of a project. To run device tests,
use `./gradlew connectedDebugAndroidTest`.
