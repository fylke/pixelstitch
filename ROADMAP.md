# Pixelstitch roadmap

## Principles

- Support Android 8.0 (API 26) and later; build the app in Kotlin with Compose.
- Use the original app as a workflow reference, not a visual specification.
  Do not reuse its assets.
- Support editing without the original lite app's feature restrictions.
- Keep projects local to the device.

## 1. Foundation — complete

- Set up the Android project, Gradle wrapper, and development environment.
- Create and reopen named projects stored privately on the device.
- Provide a placeholder workspace and report storage errors to the user.
- Verify the build and project persistence on an emulator.

Backups are disabled, so uninstalling the app deletes projects.

## 2. Pattern workspace — complete

- Extend project storage with the pattern grid, palette, and stitch progress.
- Render a grid with zoom and pan suitable for working on a pattern.
- Mark stitches as completed and highlight stitches by selected color.
- Provide a palette for navigating the pattern and undo/redo for progress edits.
- Persist changes and restore them when a project is reopened.
- Test coordinate selection, undo/redo, persistence, and large-pattern rendering.

New and existing projects start with a sample pattern until pattern creation is
available. Progress is saved automatically; undo and redo last for the current
workspace session.

## 3. Editing

- Add tools for changing individual stitches and painting multiple stitches.
- Add palette and symbol editing without the original lite restrictions.
- Include editing operations in undo/redo and persist them with the project.
- Test edits, palette changes, and undo/redo across save and reopen.

## 4. Pattern creation

- Create blank patterns and convert selected images into stitch patterns.
- Provide resizing, color reduction, thread selection, and a preview before saving.
- Handle unsupported images, invalid dimensions, and processing failures clearly.
- Test representative images and verify that created patterns reopen correctly.

## 5. Supporting workflows

- Add a fabric calculator for stitch dimensions and physical measurements.
- Expand project management and add image and PDF export/sharing.
- Test calculations, exported content, and sharing on supported Android versions.

## 6. Testing and polish

- Test representative workflows on devices and emulators, including Android 8.0.
- Refine accessibility, performance, and behavior on larger patterns.
- Review release readiness, including data safety and backup/export options.
