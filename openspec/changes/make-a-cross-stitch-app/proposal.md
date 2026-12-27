# Change: Build the Pixelstitch cross-stitch app

## Why

Pixelstitch needs a complete, local-first Android workflow for creating, editing,
tracking, and sharing cross-stitch patterns. The roadmap establishes the delivery
sequence and the constraints that keep the app usable on supported devices.

## What Changes

- Establish project creation and private local SQLite persistence.
- Preserve and expand the pattern workspace, including zoom, pan, palette filtering,
  stitch progress, and session-scoped undo/redo.
- Add stitch editing, unrestricted palette and symbol editing, project persistence,
  and undo/redo for editing operations.
- Add blank pattern creation and image-to-pattern conversion with resizing, color
  reduction, thread selection, preview, and clear failure handling.
- Add a fabric calculator and project image/PDF export and sharing.
- Complete device coverage, accessibility and performance work, and release
  readiness checks.

## Capabilities

### New Capabilities

- `project-management`: Named local projects and private persistent storage.
- `pattern-workspace`: Pattern grid rendering and stitch progress workflows.
- `pattern-editing`: Individual and painted stitch edits plus palette and symbol editing.
- `pattern-creation`: Blank and image-derived pattern creation.
- `supporting-workflows`: Fabric calculations and image/PDF export and sharing.
- `testing-and-polish`: Device compatibility, accessibility, performance, and release readiness.

### Modified Capabilities

None. This change introduces the initial OpenSpec baseline for the roadmap.

## Impact

- Android app code under `app/src/main/java/dev/pixelstitch/`.
- Private SQLite project storage in `ProjectRepository`.
- Compose UI, ViewModel state, resources, and the Android Gradle configuration.
- JVM, integration, and device tests covering persistence and representative workflows.
- No external project service or account is required.
