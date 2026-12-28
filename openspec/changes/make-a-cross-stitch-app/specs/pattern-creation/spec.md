# Pattern Creation

## ADDED Requirements

### Requirement: Prefer image-based pattern creation

The system SHALL present image import as the primary pattern-creation workflow
and make blank-pattern creation a secondary option.

#### Scenario: Start image-based creation

- **WHEN** a user starts creating a pattern
- **THEN** the image-based workflow is selected by default
- **AND** choosing an image is presented as the primary next action

#### Scenario: Choose blank-pattern creation

- **WHEN** a user explicitly chooses the secondary blank-pattern option
- **THEN** the system allows creation of a blank pattern with explicit dimensions

### Requirement: Create blank patterns

The system SHALL allow a user to create a valid blank pattern with explicit
dimensions.

#### Scenario: Create a blank pattern

- **WHEN** a user provides dimensions and creates a blank pattern
- **THEN** the system creates a project pattern with valid empty or default stitch data
- **AND** the pattern can be reopened

### Requirement: Convert images into stitch patterns

The system SHALL allow a selected image to be converted into a stitch pattern
with dimensions up to 1,024 stitches per side.

#### Scenario: Convert a supported image

- **WHEN** a user selects a supported image and confirms conversion settings
- **THEN** the system produces a pattern using the selected dimensions and palette
- **AND** presents the result in a preview before saving

### Requirement: Configure pattern conversion

The system SHALL resize images and match them against the complete available
DMC floss catalog before saving a converted pattern. Color reduction SHALL be
optional and available after the full-catalog preview.

#### Scenario: Change conversion settings

- **WHEN** a user changes size or applies an optional color limit after preview
- **THEN** the preview reflects those settings
- **AND** saving creates the pattern represented by the preview

#### Scenario: Match the full DMC catalog

- **WHEN** a user generates an image preview without setting a color limit
- **THEN** the system matches each stitch against the complete DMC catalog
- **AND** reports the approximate floss colors used by the preview

### Requirement: Validate conversion inputs

The system SHALL validate dimensions and image compatibility and SHALL present
recoverable errors for unsupported or invalid inputs.

#### Scenario: Reject unsupported content

- **WHEN** a user selects an unsupported image or corrupt image data
- **THEN** the system does not create or replace a project
- **AND** explains that the image cannot be processed

#### Scenario: Reject invalid dimensions

- **WHEN** a user provides zero, negative, or unprocessable dimensions
- **THEN** the system rejects the dimensions
- **AND** keeps the user on the creation workflow

### Requirement: Handle conversion failures

The system SHALL surface image decoding or pattern processing failures clearly
and SHALL preserve existing projects when conversion fails.

#### Scenario: Conversion processing fails

- **WHEN** conversion cannot complete
- **THEN** the system reports the processing failure
- **AND** does not silently save a partial or invalid pattern
