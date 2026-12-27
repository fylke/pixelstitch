# Pattern Workspace

## ADDED Requirements

### Requirement: Render a navigable pattern grid

The system SHALL render a pattern grid suitable for inspection and stitching,
including zoom and pan controls.

#### Scenario: Navigate a pattern

- **WHEN** a user zooms or pans the workspace
- **THEN** the grid remains aligned to pattern coordinates
- **AND** stitch selection continues to target the visible stitch under the gesture

### Requirement: Record completed stitches

The system SHALL allow the user to mark and unmark individual stitches and SHALL
persist their completion state.

#### Scenario: Toggle stitch completion

- **WHEN** a user selects a stitch
- **THEN** the system toggles that stitch's completed state
- **AND** saves the state with the project

### Requirement: Highlight stitches by palette color

The system SHALL let the user select a palette color and highlight matching stitches
in the workspace.

#### Scenario: Select a palette color

- **WHEN** a user selects a palette entry
- **THEN** stitches assigned to that palette color are visually identified
- **AND** the selection can be changed or cleared

### Requirement: Support workspace undo and redo

The system SHALL provide undo and redo for progress edits during the open workspace
session.

#### Scenario: Undo and redo a progress edit

- **WHEN** a user changes stitch completion and then activates undo
- **THEN** the completion state is restored to before the change
- **WHEN** the user activates redo
- **THEN** the completion state is restored to after the change

#### Scenario: Reopen a project

- **WHEN** the workspace is closed and reopened
- **THEN** persisted progress is restored
- **AND** the new workspace history starts empty

### Requirement: Persist pattern and palette data

The system SHALL store the pattern dimensions, stitches, palette, and completion
state with the project.

#### Scenario: Save and reopen pattern data

- **WHEN** a pattern is changed and the project is reopened
- **THEN** the dimensions, stitch assignments, palette, and completion state match
  the saved project
