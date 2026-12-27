# Project Management

## ADDED Requirements

### Requirement: Create named projects locally

The system SHALL allow a user to create a named project stored only in private
device storage.

#### Scenario: Create a project

- **WHEN** a user supplies a non-empty project name
- **THEN** the system creates a project with a unique identifier
- **AND** the project appears in the project list

#### Scenario: Reject an empty project name

- **WHEN** a user supplies an empty or whitespace-only project name
- **THEN** the system does not create a project
- **AND** the system presents a validation message

### Requirement: Reopen a saved project

The system SHALL restore a saved project and its pattern data when the user
reopens the project.

#### Scenario: Reopen an existing project

- **WHEN** a user selects a project
- **THEN** the system loads its pattern, palette, and completed stitches
- **AND** the workspace is ready for editing or progress tracking

### Requirement: Report local storage failures

The system SHALL report storage failures instead of silently replacing or discarding
project data.

#### Scenario: Project operation cannot access storage

- **WHEN** creating or loading a project fails in local storage
- **THEN** the system presents an actionable error to the user
- **AND** the system does not claim that the operation succeeded

### Requirement: Keep projects on the device

The system SHALL keep project data local and SHALL NOT enable Android app backups
that copy projects off the device.

#### Scenario: App is reinstalled or uninstalled

- **WHEN** a user uninstalls or clears the app
- **THEN** the local project data is removed
- **AND** no backup restore behavior brings projects back
