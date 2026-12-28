# Tasks

## 1. Foundation

- [x] 1.1 Set up the Kotlin/Compose Android project and Gradle wrapper.
- [x] 1.2 Create and reopen named projects in private device storage.
- [x] 1.3 Add a placeholder workspace and surface storage errors to the user.
- [x] 1.4 Verify the debug build and project persistence on an emulator.
- [x] 1.5 Keep Android backups disabled.

## 2. Pattern workspace

- [x] 2.1 Store the pattern grid, palette, and stitch progress with projects.
- [x] 2.2 Render the grid with zoom and pan.
- [x] 2.3 Mark stitches complete and highlight stitches by selected color.
- [x] 2.4 Add palette navigation and session-scoped undo/redo.
- [x] 2.5 Persist changes and restore them on reopen.
- [x] 2.6 Test coordinate selection, undo/redo, persistence, and large-grid rendering.

## 3. Pattern editing

- [x] 3.1 Add individual stitch editing.
- [x] 3.2 Add painting across multiple stitches.
- [x] 3.3 Add palette creation, rename, reorder, and color editing.
- [x] 3.4 Add symbol editing independent of the lite app restrictions.
- [x] 3.5 Include edits in undo/redo and scope history to the open workspace.
- [x] 3.6 Persist editing operations with the project.
- [x] 3.7 Test edits, palette changes, symbols, and undo/redo across reopen.

## 4. Pattern creation

- [x] 4.1 Add blank pattern creation.
- [x] 4.2 Add image selection and image-to-pattern conversion.
- [x] 4.3 Add resizing, color reduction, and thread selection.
- [x] 4.4 Provide a preview before saving.
- [x] 4.5 Handle unsupported images, invalid dimensions, and processing failures clearly.
- [ ] 4.6 Test representative images and reopen created patterns.
- [x] 4.7 Make image import the primary pattern-creation workflow and keep blank creation secondary.

## 5. Supporting workflows

- [x] 5.1 Add a fabric calculator for stitch dimensions and physical measurements.
- [x] 5.2 Expand project management workflows.
- [x] 5.3 Add image export and sharing.
- [x] 5.4 Add PDF export and sharing.
- [ ] 5.5 Test calculations, exports, and sharing on supported Android versions.

## 6. Testing and polish

- [ ] 6.1 Exercise representative workflows on devices and emulators, including API 26.
- [ ] 6.2 Improve accessibility for project, palette, grid, and action controls.
- [ ] 6.3 Improve performance and behavior for larger patterns.
- [ ] 6.4 Complete release-readiness and data-safety review.
- [ ] 6.5 Add or document backup/export behavior without enabling app backups.
- [ ] 6.6 Add hand-embroidery floss catalogs only: Anchor (candidate chart: [ThreadLookup](https://threadlookup.com/brands/anchor/)), Madeira Mouliné, COSMO No.25, Sullivans six-strand floss, and J&P Coats/Coats & Clark cotton floss; verify current catalog availability, color accuracy, and redistribution rights before including each.
- [ ] 6.7 Let users select one or more available floss-brand catalogs for image matching and choose the closest color from the selected catalog set.
- [ ] 6.8 Research the main viable nearest-color metrics (RGB plus perceptual Lab methods such as CIE76, CIE94, CMC, and CIEDE2000) and palette-reduction methods (frequency-based, median cut, Wu, octree, and k-means); expose suitable options and let users compare results from the same image and settings before choosing which pattern to save.
- [ ] 6.9 Let users pin or replace a generated palette color, then recompute the remaining palette and stitch assignments while preserving that manual choice as a constraint.
