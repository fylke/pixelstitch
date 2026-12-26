# Pixelstitch

Pixelstitch is an Android app for cross-stitch patterns, written in Kotlin.
Create and reopen locally stored projects, explore their sample pattern, and
mark stitches complete. Pinch to zoom, drag to pan, and select a palette color
to highlight matching stitches. Progress is saved automatically; undo and redo
are available while the project is open. Creating custom patterns and editing
stitch colors are planned for later milestones.

Projects are stored privately on the device. Backups are disabled, so
uninstalling the app deletes them.

See the [roadmap](ROADMAP.md) for planned milestones.

The app requires Android 8.0 (API 26) or later. To build a debug APK:

```sh
./gradlew assembleDebug
```

Run the device tests on a connected Android device or emulator with
`./gradlew connectedDebugAndroidTest`. See the
[development container guide](.devcontainer/README.md) for SDK setup.

The [nightly workflow](.github/workflows/nightly.yml) builds and lints the app
and runs device tests on an Android 8.0 emulator at 02:17 UTC. It can also be
started manually from GitHub Actions.