# Pixelstitch

Pixelstitch is an Android app for cross-stitch patterns, written in Kotlin.
Create blank patterns or convert a selected image into a pattern. Image
conversion lets you set the dimensions, select from generic thread colors,
limit the number of colors, and preview the result before saving. Patterns can
be up to 256 stitches per side. Transparent image pixels are placed on white.
After changing image settings, generate a new preview before creating the project.

Open locally stored projects to edit stitch colors and palettes or mark
stitches complete. Pinch to zoom, drag to pan, and select a palette color to
highlight matching stitches. Progress is saved automatically; undo and redo
are available while the project is open.

Projects are stored privately on the device. Backups are disabled, so
uninstalling the app deletes them.

See the [OpenSpec tasks](openspec/changes/make-a-cross-stitch-app/tasks.md) for
planned milestones.

The app requires Android 8.0 (API 26) or later. To build a debug APK:

```sh
./gradlew assembleDebug
```

## Checks and tests

Run Kotlin formatting and static analysis checks, plus GitHub Actions workflow
validation (`actionlint` is included in the development container):

```sh
./gradlew ktlintCheck detekt
actionlint
```

Existing Kotlin findings are recorded in the baselines in `app/`; new findings
fail the checks. Remove entries as issues are fixed rather than regenerating the
baselines to hide new findings.

Run the JVM unit tests without a device:

```sh
./gradlew testDebugUnitTest
```

Generate Kover coverage reports for the debug JVM unit tests with:

```sh
./gradlew :app:koverHtmlReportDebug :app:koverXmlReportDebug
```

The HTML report is at `app/build/reports/kover/htmlDebug/index.html` and the
XML report at `app/build/reports/kover/reportDebug.xml`. These reports do not
include Android device tests and do not enforce a coverage threshold.

Run the Android integration tests (Compose components and SQLite) or the
end-to-end tests on a connected device or emulator:

```sh
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=dev.pixelstitch.integration
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=dev.pixelstitch.e2e
```

Run all device tests together with `./gradlew connectedDebugAndroidTest`.
See the [development container guide](.devcontainer/README.md) for SDK setup.

The [fast checks](.github/workflows/checks.yml) run on pull requests. The
[nightly workflow](.github/workflows/nightly.yml) runs those checks and all
device tests on an Android 8.0 emulator at 02:17 UTC. Both can also be started
manually from GitHub Actions.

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