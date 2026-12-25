# Pixelstitch

Pixelstitch is an Android app for cross-stitch patterns, written in Kotlin.
It currently supports creating and opening locally stored projects; the pattern
workspace is not implemented yet. Projects are stored privately on the device.
Backups are disabled, so uninstalling the app deletes them.

See the [roadmap](ROADMAP.md) for planned milestones.

The app requires Android 8.0 (API 26) or later. To build a debug APK:

```sh
./gradlew assembleDebug
```

Run the device tests on a connected Android device or emulator with
`./gradlew connectedDebugAndroidTest`. See the
[development container guide](.devcontainer/README.md) for SDK setup.