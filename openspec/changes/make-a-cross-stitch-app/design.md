# Design

## Context

Pixelstitch is a Kotlin/Jetpack Compose Android app targeting API 26 and later.
Projects are local to the device. SQLite is the source of truth, and database
operations that may perform disk I/O run off the main thread through the
ViewModel's `Dispatchers.IO` pattern. Backups remain disabled.

The original lite app is used only as a workflow reference. It does not provide
assets or visual specifications, and its feature restrictions must not constrain
the new app.

## Goals / Non-Goals

**Goals:**
- Keep project data private and recoverable when the app and project are reopened.
- Make large pattern rendering and editing responsive.
- Persist completed stitches and pattern edits without losing existing project data.
- Surface storage, image, dimension, conversion, export, and sharing failures clearly.
- Support Android 8.0 and later.

**Non-Goals:**
- Cloud sync, accounts, or cross-device project storage.
- Reusing original app assets or copying its visual design.
- Enabling Android backups or retaining projects after app uninstallation.
- Backend processing or a remote pattern service.

## Decisions

- Use one private SQLite database for projects, patterns, palettes, and progress.
- Preserve SQLite schema compatibility with migrations and migration tests.
- Keep undo/redo history in the open workspace state; do not persist edit history.
- Render stitch edits and progress as pattern data and persist them through repository
  operations after successful validation.
- Keep all image decoding and pattern conversion work off the UI thread.
- Implement export and sharing with Android APIs and return the operation outcome to
  the UI.
- Represent unsupported images and invalid dimensions as recoverable validation or
  processing errors rather than silent fallbacks.

## Risks / Trade-offs

- **Large patterns:** Grid rendering and snapshot-based updates can be expensive.
  Mitigate with existing geometry helpers, bounded redraws, and device-performance tests.
- **Image conversion quality:** Conversion settings may vary across images.
  Show preview and settings before saving and verify the resulting pattern data.
- **Schema evolution:** Future edit fields may alter stored data. Use additive migrations
  where possible and test upgrades against existing databases.
- **Export compatibility:** Android sharing varies by API level. Use current Android
  content-provider patterns and test at API 26 and later.
