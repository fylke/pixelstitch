# Testing and Polish

## ADDED Requirements

### Requirement: Support Android 8.0 and later

The app SHALL build and perform representative workflows on Android 8.0 (API 26)
and later Android versions supported by the project.

#### Scenario: Use a supported device

- **WHEN** representative project, workspace, creation, and sharing workflows run
  on API 26 or later
- **THEN** the workflows complete or present recoverable platform-specific errors

### Requirement: Test representative workflows

The project SHALL include automated coverage for representative project, grid,
editing, creation, persistence, export, and sharing behavior.

#### Scenario: Run the relevant test suites

- **WHEN** the repository's unit or device test suites run
- **THEN** failures identify the affected workflow
- **AND** persistence and coordinate behavior are covered without requiring a device
  where JVM tests are sufficient

### Requirement: Provide accessible controls

The system SHALL provide accessible labels and usable interaction behavior for
project, palette, grid, and primary action controls.

#### Scenario: Navigate with accessibility services

- **WHEN** a user enables accessibility services
- **THEN** actionable controls expose meaningful labels
- **AND** essential workflows remain usable through supported accessibility actions

### Requirement: Maintain responsive large-pattern behavior

The system SHALL keep workspace rendering and editing responsive for larger
patterns and SHALL avoid blocking the UI thread with storage or processing work.

#### Scenario: Use a large pattern

- **WHEN** a user renders or edits a large pattern
- **THEN** the UI remains responsive
- **AND** database or image processing operations complete off the UI thread

### Requirement: Maintain release readiness

The project SHALL preserve private local storage, release-build correctness,
data-safety disclosures, and the intended backup/export behavior before release.

#### Scenario: Prepare a release

- **WHEN** release-readiness checks are run
- **THEN** the app builds and passes relevant checks
- **AND** local project loss and export behavior remain consistent with the roadmap
