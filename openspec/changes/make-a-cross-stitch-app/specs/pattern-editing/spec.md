# Pattern Editing

## ADDED Requirements

### Requirement: Edit individual stitches

The system SHALL allow the user to change an individual stitch's palette assignment
or remove it.

#### Scenario: Change a stitch

- **WHEN** a user selects an edit tool and a stitch
- **THEN** the system applies the selected edit to that stitch
- **AND** the pattern state reflects the edit

### Requirement: Paint multiple stitches

The system SHALL allow the user to apply a selected stitch edit across multiple
stitches with a gesture or drag operation.

#### Scenario: Paint a stitch pattern

- **WHEN** a user drags an editing tool across the grid
- **THEN** the system applies the selected edit to the touched stitch coordinates
- **AND** repeated overlapping touches do not create duplicate editing operations

### Requirement: Edit unrestricted palette entries

The system SHALL allow the user to create, rename, reorder, recolor, and remove
palette entries as allowed by pattern validity.

#### Scenario: Change a palette color

- **WHEN** a user updates a palette entry
- **THEN** the system updates the entry and matching stitch references consistently
- **AND** the project remains valid

### Requirement: Edit pattern symbols

The system SHALL allow a unique readable stitch symbol or floss code of up to
six characters to be assigned and changed independently of any restriction
inherited from the original lite app.

#### Scenario: Change a stitch symbol

- **WHEN** a user assigns or changes a symbol for a palette entry
- **THEN** the pattern displays and persists the selected symbol
- **AND** duplicate or unsupported symbols are rejected or resolved clearly

### Requirement: Undo and redo pattern edits

The system SHALL include pattern, palette, and symbol edits in workspace-scoped
undo and redo history.

#### Scenario: Undo a palette edit

- **WHEN** a user edits the palette and activates undo
- **THEN** the palette returns to its previous valid state
- **AND** redo restores the palette edit

### Requirement: Persist pattern edits

The system SHALL persist accepted edit operations with the project and SHALL surface
storage failures.

#### Scenario: Reopen after editing

- **WHEN** editing operations complete successfully and the project is reopened
- **THEN** the saved stitches, palette, and symbols are restored
