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

## Tests

Run the JVM unit tests without a device:

```sh
./gradlew testDebugUnitTest
```

Run the Android integration tests (Compose components and SQLite) or the
end-to-end tests on a connected device or emulator:

```sh
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=dev.pixelstitch.integration
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=dev.pixelstitch.e2e
```

Run all device tests together with `./gradlew connectedDebugAndroidTest`.
See the [development container guide](.devcontainer/README.md) for SDK setup.

The [nightly workflow](.github/workflows/nightly.yml) builds and lints the app
and runs JVM unit tests and all device tests on an Android 8.0 emulator at
02:17 UTC. It can also be started manually from GitHub Actions.

## Releases

Releases run the nightly checks before building and publishing a signed APK.
Create a tag in the form `vMAJOR.MINOR.PATCH` that matches `versionName` in
[`app/build.gradle.kts`](app/build.gradle.kts); increment `versionCode` for each
release. Pushing the tag creates a GitHub Release with generated notes. An
existing release is not overwritten.

Before the first release, configure these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`: the base64-encoded release keystore.
- `ANDROID_KEYSTORE_PASSWORD`: the keystore password.
- `ANDROID_KEY_ALIAS`: the signing key alias.
- `ANDROID_KEY_PASSWORD`: the key password.

Keep the keystore and its passwords backed up securely outside the repository.
Use the same signing key for future updates; losing it prevents normally signed
updates to installed copies.