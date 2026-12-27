# Supporting Workflows

## ADDED Requirements

### Requirement: Calculate fabric dimensions

The system SHALL calculate stitch dimensions and physical fabric measurements
from pattern and fabric settings.

#### Scenario: Calculate by stitch count

- **WHEN** a user provides fabric count and pattern dimensions
- **THEN** the system reports fabric size in supported measurement units
- **AND** invalid or zero inputs are rejected clearly

#### Scenario: Change measurement units

- **WHEN** a user changes between supported measurement units
- **THEN** the calculator converts the displayed result consistently

### Requirement: Export and share project images

The system SHALL allow the user to export and share a visual image representation
of a project.

#### Scenario: Share an exported image

- **WHEN** a user chooses image export and sharing
- **THEN** the system creates a shareable image through Android sharing APIs
- **AND** reports export or sharing failures

### Requirement: Export and share project PDFs

The system SHALL allow the user to export and share a PDF representation of a
project.

#### Scenario: Share an exported PDF

- **WHEN** a user chooses PDF export and sharing
- **THEN** the system creates a shareable PDF through Android sharing APIs
- **AND** reports export or sharing failures

### Requirement: Manage project files

The system SHALL provide project-management workflows sufficient to find, open,
and organize saved local projects.

#### Scenario: View local projects

- **WHEN** a user opens project management
- **THEN** the system lists locally saved projects
- **AND** the user can open or act on a valid project
