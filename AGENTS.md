# Agent guide

## Project

- Pixelstitch is a Kotlin/Jetpack Compose Android app for cross-stitch patterns.
  See [ROADMAP.md](ROADMAP.md) for scope and milestones.
- Support Android 8.0 (API 26) and later. Use the original app only as a
  workflow reference; do not reuse its assets or copy its visual design.
- Projects are stored locally. Backups are disabled; preserve this behavior
  unless explicitly changing the app's data-safety policy.

## Structure and conventions

- `app/src/main/java/dev/pixelstitch/`: Compose screens, grid geometry,
  application setup, and `ProjectViewModel`.
- `app/src/main/java/dev/pixelstitch/data/ProjectRepository.kt`: SQLite storage,
  schema upgrades, and sample-pattern creation. Preserve existing project data
  and add migration tests when changing the schema.
- Keep database operations off the main thread, following the ViewModel's
  `Dispatchers.IO` pattern. Surface storage errors rather than silently
  replacing or discarding data.
- Put user-facing text in `app/src/main/res/values/strings.xml` and follow
  existing Compose and Kotlin patterns.
- Progress is persisted; undo/redo history is scoped to the open workspace.

## Build and test

Use JDK 17, Android SDK 36, and the Gradle wrapper. The
[dev container](.devcontainer/README.md) provides the build tools but does not
include an emulator or automatically expose host devices.

```sh
./gradlew assembleDebug lintDebug
./gradlew testDebugUnitTest
./gradlew :app:koverHtmlReportDebug :app:koverXmlReportDebug
./gradlew ktlintCheck detekt
actionlint
./gradlew connectedDebugAndroidTest
```

- JVM unit tests live in `app/src/test/`.
- Kover reports cover JVM unit tests only, not Android device tests; reports are
  under `app/build/reports/kover/`.
- Android integration tests, including Compose and real SQLite tests, live in
  `app/src/androidTest/java/dev/pixelstitch/integration/`.
- End-to-end tests live in `app/src/androidTest/java/dev/pixelstitch/e2e/`.
- Device tests require a connected device or emulator. For individual suite
  commands, see [README.md](README.md#checks-and-tests). Nightly CI runs all
  device tests on API 26; the release workflow reuses those checks.
- Existing Kotlin lint findings are baselined in `app/`; avoid regenerating
  baselines to suppress new findings.
- Run the smallest relevant tests for a change; include device tests for
  affected Android UI or SQLite behavior.

## Git and releases

- Use conventional commit subjects when creating commits.
- Release tags must match the app's `versionName`; see
  [README.md](README.md#releases) for signing and release requirements.
- Do not commit APKs, signing keys, credentials, or other generated artifacts.
